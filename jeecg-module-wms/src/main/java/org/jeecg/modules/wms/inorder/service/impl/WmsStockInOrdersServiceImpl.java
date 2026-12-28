package org.jeecg.modules.wms.inorder.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.jeecg.common.exception.JeecgBootBizTipException;
import org.jeecg.modules.wms.goods.mapper.WmsCargoOwnersMapper;
import org.jeecg.modules.wms.inorder.entity.WmsStockInOrderItems;
import org.jeecg.modules.wms.inorder.entity.WmsStockInOrders;
import org.jeecg.modules.wms.inorder.mapper.WmsStockInOrderItemsMapper;
import org.jeecg.modules.wms.inorder.mapper.WmsStockInOrdersMapper;
import org.jeecg.modules.wms.inorder.service.IWmsStockInOrdersService;
import org.jeecg.modules.wms.inorder.vo.WmsStockInOrdersPage;
import org.jeecg.modules.wms.warehouse.entity.WmsWarehouses;
import org.jeecg.modules.wms.warehouse.mapper.WmsWarehousesMapper;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static org.jeecg.modules.wms.config.WarehouseDictEnum.*;

@Service
@RequiredArgsConstructor
@Transactional(rollbackFor = Exception.class)
public class WmsStockInOrdersServiceImpl extends ServiceImpl<WmsStockInOrdersMapper, WmsStockInOrders>
        implements IWmsStockInOrdersService {

    private static final Set<String> ORDER_TYPES = Set.of(INBOUND_TYPE_PURCHASE.getCode(),
            INBOUND_TYPE_FBA_RETURN.getCode(), INBOUND_TYPE_OTHER.getCode());

    private final WmsStockInOrderItemsMapper itemsMapper;
    private final WmsWarehousesMapper warehousesMapper;
    private final WmsCargoOwnersMapper ownersMapper;
    private final StringRedisTemplate redis;

    @Override
    public WmsStockInOrders add(WmsStockInOrdersPage page) {
        List<WmsStockInOrderItems> items = page.getWmsStockInOrderItemsList();
        WmsStockInOrders order = new WmsStockInOrders();
        fillDraft(order, page, items == null ? List.of() : items);
        order.setOrderNumber(generateOrderNumber());
        order.setStatus(INBOUND_INITIAL.getCode());
        order.setTotalReceivedQuantity(0).setTotalShelvedQuantity(0).setTotalDefectiveQuantity(0);
        baseMapper.insert(order);
        if (items != null) {
            insertItems(order.getId(), items);
        }
        return order;
    }

    private String generateOrderNumber() {
        String day = LocalDate.now(ZoneId.of("Asia/Shanghai")).format(DateTimeFormatter.BASIC_ISO_DATE);
        String prefix = "ASN" + day;
        String key = "wms:asn_number" + day;
        if (!Boolean.TRUE.equals(redis.hasKey(key))) {
            // 同一天首次建单或 Redis 丢失计数时，先恢复已有最大值。并发初始化只允许一个请求写入。
            long used = baseMapper.maxOrderSequence(prefix + "%");
            redis.opsForValue().setIfAbsent(key, Long.toString(used), Duration.ofDays(1).plusSeconds(10));
        }
        Long sequence = redis.opsForValue().increment(key);
        if (sequence == null) {
            throw new JeecgBootBizTipException("入库单号生成失败，请重试");
        }
        return prefix + String.format(Locale.ROOT, "%04d", sequence);
    }

    @Override
    public void importOrders(List<WmsStockInOrdersPage> pages) {
        // 整个文件共用外层事务。任何一张单据失败都不保留半份导入结果。
        pages.forEach(this::add);
    }

    @Override
    public void updateMain(WmsStockInOrdersPage page) {
        WmsStockInOrders order = lockDraft(page.getId());
        List<WmsStockInOrderItems> items = page.getWmsStockInOrderItemsList();
        // 未传明细表示只改表头。明确传入 [] 才是清空明细。
        fillDraft(order, page, items == null ? itemsMapper.selectByMainId(order.getId()) : items);
        baseMapper.updateById(order);
        if (items != null) {
            itemsMapper.deleteByMainId(order.getId());
            insertItems(order.getId(), items);
        }
    }

    private void fillDraft(WmsStockInOrders order, WmsStockInOrdersPage page, List<WmsStockInOrderItems> items) {
        // 只接受制单人员能填写的字段，不接受客户端指定单号、状态、实收数或审计字段。
        order.setOrderType(trim(page.getOrderType())).setSourceNumber(trim(page.getSourceNumber()))
                .setOwnerId(trim(page.getOwnerId())).setWarehouseId(trim(page.getWarehouseId()))
                .setExpectedArrivalTime(page.getExpectedArrivalTime()).setRemarks(page.getRemarks());
        order.setTotalExpectedQuantity(validateAndSum(order, items));
    }

    private int validateAndSum(WmsStockInOrders order, List<WmsStockInOrderItems> items) {
        if (order.getWarehouseId() == null) {
            throw new JeecgBootBizTipException("请选择仓库");
        }
        WmsWarehouses warehouse = warehousesMapper.selectById(order.getWarehouseId());
        if (warehouse == null || !STATUS_ACTIVE.getCode().equals(warehouse.getStatus())) {
            throw new JeecgBootBizTipException("请选择已启用的仓库");
        }
        if (order.getOrderType() != null && !ORDER_TYPES.contains(order.getOrderType())) {
            throw new JeecgBootBizTipException("入库类型无效");
        }
        if (order.getOwnerId() != null && ownersMapper.selectById(order.getOwnerId()) == null) {
            throw new JeecgBootBizTipException("货主不存在");
        }
        if (items.isEmpty()) {
            return 0;
        }
        if (order.getOwnerId() == null) {
            throw new JeecgBootBizTipException("填写商品明细时必须选择货主");
        }
        Set<String> productIds = new HashSet<>();
        long total = 0;
        for (WmsStockInOrderItems item : items) {
            if (item == null || !StringUtils.hasText(item.getProductId())) {
                throw new JeecgBootBizTipException("请选择明细商品");
            }
            if (!productIds.add(item.getProductId())) {
                throw new JeecgBootBizTipException("同一入库单不能重复选择商品，请合并数量");
            }
            if (item.getExpectedQuantity() == null || item.getExpectedQuantity() <= 0) {
                throw new JeecgBootBizTipException("采购数量必须为正整数且不超过 2147483647");
            }
            total += item.getExpectedQuantity();
        }
        if (total > Integer.MAX_VALUE) {
            throw new JeecgBootBizTipException("预期总数量超出上限");
        }
        if (itemsMapper.countOwnerProducts(order.getOwnerId(), productIds) != productIds.size()) {
            throw new JeecgBootBizTipException("明细中有不存在或不属于当前货主的商品");
        }
        return (int) total;
    }

    private void insertItems(String orderId, List<WmsStockInOrderItems> items) {
        for (WmsStockInOrderItems input : items) {
            WmsStockInOrderItems row = new WmsStockInOrderItems().setOrderId(orderId)
                    .setProductId(input.getProductId()).setExpectedQuantity(input.getExpectedQuantity())
                    .setRemarks(input.getRemarks()).setStatus(INBOUND_DETAIL_INITIAL.getCode())
                    .setReceivedQuantity(0).setDefectiveQuantity(0).setShelvedQuantity(0);
            itemsMapper.insert(row);
        }
    }

    @Override
    public void delBatchMain(Collection<String> ids) {
        if (ids.isEmpty()) {
            throw new JeecgBootBizTipException("请选择入库单");
        }
        // 批量操作使用相同的锁定顺序，避免两人倒序选择相同单据时相互等待。
        for (String id : ids.stream().distinct().sorted().toList()) {
            lockDraft(id);
            itemsMapper.deleteByMainId(id);
            baseMapper.deleteById(id);
        }
    }

    @Override
    public void submitAudit(String id) {
        WmsStockInOrders order = lockDraft(id);
        List<WmsStockInOrderItems> items = itemsMapper.selectByMainId(id);
        if (items.isEmpty()) {
            throw new JeecgBootBizTipException("提交审核前请填写入库单明细");
        }
        order.setTotalExpectedQuantity(validateAndSum(order, items));
        baseMapper.updateById(order.setStatus(INBOUND_SUBMIT_AUDIT.getCode()));
    }

    @Override
    public void audit(String id, String status) {
        if (!INBOUND_APPROVED.getCode().equals(status) && !INBOUND_REJECTED.getCode().equals(status)) {
            throw new JeecgBootBizTipException("请选择审核通过或审核失败");
        }
        WmsStockInOrders order = lockOrder(id);
        if (!INBOUND_SUBMIT_AUDIT.getCode().equals(order.getStatus())) {
            throw new JeecgBootBizTipException("只有已提交审核的入库单才能审核");
        }
        baseMapper.updateById(order.setStatus(status));
    }

    private WmsStockInOrders lockDraft(String id) {
        WmsStockInOrders order = lockOrder(id);
        if (!INBOUND_INITIAL.getCode().equals(order.getStatus()) && !INBOUND_REJECTED.getCode().equals(order.getStatus())) {
            throw new JeecgBootBizTipException("只有初始或审核失败的入库单可以修改、删除或提交");
        }
        return order;
    }

    private WmsStockInOrders lockOrder(String id) {
        if (!StringUtils.hasText(id)) {
            throw new JeecgBootBizTipException("入库单ID不能为空");
        }
        WmsStockInOrders order = baseMapper.lockById(id);
        if (order == null) {
            throw new JeecgBootBizTipException("入库单不存在");
        }
        return order;
    }

    private static String trim(String value) {
        return StringUtils.hasText(value) ? value.strip() : null;
    }
}
