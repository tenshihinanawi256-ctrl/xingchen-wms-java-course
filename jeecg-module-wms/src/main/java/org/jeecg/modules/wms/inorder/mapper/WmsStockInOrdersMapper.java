package org.jeecg.modules.wms.inorder.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.jeecg.modules.wms.inorder.entity.WmsStockInOrders;

public interface WmsStockInOrdersMapper extends BaseMapper<WmsStockInOrders> {
    WmsStockInOrders lockById(@Param("id") String id);

    long maxOrderSequence(@Param("pattern") String pattern);
}
