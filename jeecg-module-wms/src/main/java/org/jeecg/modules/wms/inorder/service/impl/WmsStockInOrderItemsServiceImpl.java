package org.jeecg.modules.wms.inorder.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.modules.wms.inorder.entity.WmsStockInOrderItems;
import org.jeecg.modules.wms.inorder.mapper.WmsStockInOrderItemsMapper;
import org.jeecg.modules.wms.inorder.service.IWmsStockInOrderItemsService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class WmsStockInOrderItemsServiceImpl extends ServiceImpl<WmsStockInOrderItemsMapper, WmsStockInOrderItems>
        implements IWmsStockInOrderItemsService {

    @Override
    public List<WmsStockInOrderItems> selectByMainId(String mainId) {
        return baseMapper.selectByMainId(mainId);
    }
}
