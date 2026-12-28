package org.jeecg.modules.wms.inorder.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import lombok.RequiredArgsConstructor;
import org.apache.shiro.SecurityUtils;
import org.jeecg.common.config.TenantContext;
import org.jeecg.common.exception.JeecgBootBizTipException;
import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.modules.wms.inorder.entity.WmsReceiveTask;
import org.jeecg.modules.wms.inorder.entity.WmsStockInOrderItems;
import org.jeecg.modules.wms.inorder.entity.WmsStockInOrders;
import org.jeecg.modules.wms.inorder.mapper.WmsReceiveTaskMapper;
import org.jeecg.modules.wms.inorder.mapper.WmsStockInOrderItemsMapper;
import org.jeecg.modules.wms.inorder.mapper.WmsStockInOrdersMapper;
import org.jeecg.modules.wms.warehouse.entity.WmsWarehouses;
import org.jeecg.modules.wms.warehouse.mapper.WmsWarehousesMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

import static org.jeecg.modules.wms.config.WarehouseDictEnum.*;

@Service
@RequiredArgsConstructor
public class ReceiveTaskService {
    private final WmsStockInOrdersMapper ordersMapper;
    private final WmsStockInOrderItemsMapper itemsMapper;
    private final WmsWarehousesMapper warehousesMapper;
    private final WmsReceiveTaskMapper tasksMapper;

    @Transactional(rollbackFor = Exception.class)
    public int create(List<String> orderIds, String operator) {
        if (orderIds == null || orderIds.isEmpty() || orderIds.stream().anyMatch(id -> !StringUtils.hasText(id))) {
            throw new JeecgBootBizTipException("请选择入库单");
        }
        int tenantId = currentTenant();
        if (!StringUtils.hasText(operator) || !tasksMapper.isTenantUser(tenantId, operator)) {
            throw new JeecgBootBizTipException("请选择当前租户的有效执行人");
        }
        int count = 0;
        for (String id : orderIds.stream().distinct().sorted().toList()) {
            WmsStockInOrders order = ordersMapper.lockById(id);
            if (order == null || !INBOUND_APPROVED.getCode().equals(order.getStatus())) {
                throw new JeecgBootBizTipException("只有审核通过的入库单才能创建收货任务");
            }
            WmsWarehouses warehouse = warehousesMapper.selectById(order.getWarehouseId());
            if (warehouse == null || !STATUS_ACTIVE.getCode().equals(warehouse.getStatus())) {
                throw new JeecgBootBizTipException("收货仓库未启用");
            }
            List<WmsStockInOrderItems> items = itemsMapper.selectByMainId(id);
            if (items.isEmpty()) {
                throw new JeecgBootBizTipException("入库单缺少明细，不能派单");
            }
            for (WmsStockInOrderItems item : items) {
                if (!INBOUND_DETAIL_INITIAL.getCode().equals(item.getStatus())
                        || item.getExpectedQuantity() == null || item.getExpectedQuantity() <= 0) {
                    throw new JeecgBootBizTipException("入库明细状态或采购数量有误");
                }
                // 派单不代表收货，任务完成量保持为 0，库存不变。
                String taskId = IdWorker.getIdStr();
                WmsReceiveTask task = new WmsReceiveTask().setId(taskId).setTaskNumber("TSK" + taskId)
                        .setTaskType(TASK_TYPE_RECEIVING.getCode()).setTaskStatus(TASK_STATUS_CREATED.getCode())
                        .setStockInOrderId(id).setStockInOrderItemId(item.getId()).setProductId(item.getProductId())
                        .setTargetWarehouseId(order.getWarehouseId()).setOperator(operator).setTenantId(tenantId)
                        .setQuantity(item.getExpectedQuantity()).setCompletedQuantity(0);
                tasksMapper.insert(task);
                itemsMapper.updateById(item.setStatus(INBOUND_DETAIL_RECEIVING.getCode()));
                count++;
            }
            ordersMapper.updateById(order.setStatus(INBOUND_RECEIVING.getCode()));
        }
        return count;
    }

    public IPage<WmsReceiveTask> list(IPage<WmsReceiveTask> page, WmsReceiveTask filter) {
        return tasksMapper.listReceiving(page, currentTenant(), filter);
    }

    private int currentTenant() {
        String value = TenantContext.getTenant();
        LoginUser user = (LoginUser) SecurityUtils.getSubject().getPrincipal();
        if (value == null || !value.matches("[0-9]{1,9}") || !tasksMapper.isTenantUser(Integer.parseInt(value), user.getId())) {
            throw new JeecgBootBizTipException("请先选择有权限的租户");
        }
        return Integer.parseInt(value);
    }
}
