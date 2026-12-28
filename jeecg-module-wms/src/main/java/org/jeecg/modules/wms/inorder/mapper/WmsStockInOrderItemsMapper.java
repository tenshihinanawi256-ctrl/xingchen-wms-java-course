package org.jeecg.modules.wms.inorder.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.jeecg.modules.wms.inorder.entity.WmsStockInOrderItems;

import java.util.Collection;
import java.util.List;

public interface WmsStockInOrderItemsMapper extends BaseMapper<WmsStockInOrderItems> {
    int deleteByMainId(@Param("mainId") String mainId);

    List<WmsStockInOrderItems> selectByMainId(@Param("mainId") String mainId);

    int countOwnerProducts(@Param("ownerId") String ownerId, @Param("ids") Collection<String> ids);
}
