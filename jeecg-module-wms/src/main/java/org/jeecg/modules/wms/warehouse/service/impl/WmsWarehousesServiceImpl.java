package org.jeecg.modules.wms.warehouse.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.common.exception.JeecgBootBizTipException;
import org.jeecg.modules.wms.warehouse.entity.WmsWarehouses;
import org.jeecg.modules.wms.warehouse.mapper.WmsWarehousesMapper;
import org.jeecg.modules.wms.warehouse.service.IWmsWarehousesService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Collection;
import java.util.List;

import static org.jeecg.modules.wms.config.WarehouseDictEnum.STATUS_ACTIVE;
import static org.jeecg.modules.wms.config.WarehouseDictEnum.STATUS_CREATED;
import static org.jeecg.modules.wms.config.WarehouseDictEnum.STATUS_INACTIVE;

@Service
public class WmsWarehousesServiceImpl extends ServiceImpl<WmsWarehousesMapper, WmsWarehouses> implements IWmsWarehousesService {

    @Override
    public void add(WmsWarehouses warehouse) {
        prepareNew(warehouse);
        checkCodeAvailable(warehouse.getWarehouseCode(), null);
        save(warehouse);
    }

    private void prepareNew(WmsWarehouses warehouse) {
        validateDetails(warehouse);
        // 新增时不采信客户端提交的主键和状态。
        warehouse.setId(null).setStatus(STATUS_CREATED.getCode());
    }

    // Excel 导入走 saveBatch，也要统一初始状态。批内重复由唯一索引拦截。
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean saveBatch(Collection<WmsWarehouses> warehouses, int batchSize) {
        warehouses.forEach(this::prepareNew);
        return super.saveBatch(warehouses, batchSize);
    }

    @Override
    public void edit(WmsWarehouses warehouse) {
        requireId(warehouse.getId());
        validateDetails(warehouse);
        checkCodeAvailable(warehouse.getWarehouseCode(), warehouse.getId());

        // 只写资料字段，避免旧弹窗中的 status 覆盖其他人刚完成的启用或禁用。
        WmsWarehouses changes = new WmsWarehouses()
                .setId(warehouse.getId())
                .setWarehouseCode(warehouse.getWarehouseCode())
                .setWarehouseName(warehouse.getWarehouseName())
                .setWarehouseAttr(warehouse.getWarehouseAttr());
        if (!updateById(changes)) {
            throw new JeecgBootBizTipException("仓库不存在");
        }
    }

    private void validateDetails(WmsWarehouses warehouse) {
        if (!StringUtils.hasText(warehouse.getWarehouseCode())) {
            throw new JeecgBootBizTipException("仓库代码不能为空");
        }
        if (!StringUtils.hasText(warehouse.getWarehouseName()) || !StringUtils.hasText(warehouse.getWarehouseAttr())) {
            throw new JeecgBootBizTipException("仓库名称和仓库属性不能为空");
        }
        warehouse.setWarehouseCode(warehouse.getWarehouseCode().strip());
    }

    private void checkCodeAvailable(String code, String excludedId) {
        // 编辑时排除自己，改名称但保留原代码时就不会误报。并发提交仍由数据库唯一索引兜底。
        LambdaQueryWrapper<WmsWarehouses> query = new LambdaQueryWrapper<WmsWarehouses>()
                .eq(WmsWarehouses::getWarehouseCode, code)
                .ne(excludedId != null, WmsWarehouses::getId, excludedId);
        if (count(query) > 0) {
            throw new JeecgBootBizTipException("仓库代码已存在");
        }
    }

    @Override
    public void enable(String id) {
        changeStatus(id, STATUS_ACTIVE.getCode(), "只有创建或禁用状态的仓库才能启用",
                STATUS_CREATED.getCode(), STATUS_INACTIVE.getCode());
    }

    @Override
    public void disable(String id) {
        changeStatus(id, STATUS_INACTIVE.getCode(), "只有启用状态的仓库才能禁用", STATUS_ACTIVE.getCode());
    }

    private void changeStatus(String id, String target, String error, String... allowed) {
        requireId(id);
        // 把允许的旧状态写进同一条 UPDATE 的 WHERE，两个请求同时启用时只有一个能成功。
        LambdaUpdateWrapper<WmsWarehouses> condition = new LambdaUpdateWrapper<WmsWarehouses>()
                .eq(WmsWarehouses::getId, id)
                .in(WmsWarehouses::getStatus, List.of(allowed));
        if (!update(new WmsWarehouses().setStatus(target), condition)) {
            throw new JeecgBootBizTipException(getById(id) == null ? "仓库不存在" : error);
        }
    }

    private void requireId(String id) {
        if (!StringUtils.hasText(id)) {
            throw new JeecgBootBizTipException("仓库ID不能为空");
        }
    }
}
