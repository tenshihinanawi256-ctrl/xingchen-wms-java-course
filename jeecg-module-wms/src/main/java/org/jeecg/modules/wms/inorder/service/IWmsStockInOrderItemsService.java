package org.jeecg.modules.wms.inorder.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.jeecg.modules.wms.inorder.entity.WmsStockInOrderItems;

import java.util.List;

public interface IWmsStockInOrderItemsService extends IService<WmsStockInOrderItems> {
    List<WmsStockInOrderItems> selectByMainId(String mainId);
}
