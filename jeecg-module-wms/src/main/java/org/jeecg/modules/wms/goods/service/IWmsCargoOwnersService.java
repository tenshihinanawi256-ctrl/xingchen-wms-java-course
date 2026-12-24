package org.jeecg.modules.wms.goods.service;

import org.jeecg.modules.wms.goods.entity.WmsCargoOwners;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * @Description: 货主表
 * @Author: jeecg-boot
 * @Date: 2026-12-24
 * @Version: V1.0
 */
public interface IWmsCargoOwnersService extends IService<WmsCargoOwners> {

    /**
     * 添加
     */
    public void add(WmsCargoOwners wmsCargoOwners);

    /**
     * 生成货主编码
     * 编码规则为"C"+ 至少5位的递增序号 例如 C00001 C00002
     * Redis中的 WMS_CARGO_OWNERS_CODE 键 用于保存当前的序号
     */
    String generateOwnerCode();
}
