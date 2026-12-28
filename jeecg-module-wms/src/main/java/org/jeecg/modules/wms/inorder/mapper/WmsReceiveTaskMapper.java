package org.jeecg.modules.wms.inorder.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import org.apache.ibatis.annotations.Param;
import org.jeecg.modules.wms.inorder.entity.WmsReceiveTask;

public interface WmsReceiveTaskMapper extends BaseMapper<WmsReceiveTask> {
    boolean isTenantUser(@Param("tenantId") int tenantId, @Param("userId") String userId);

    IPage<WmsReceiveTask> listReceiving(IPage<WmsReceiveTask> page, @Param("tenantId") int tenantId,
                                      @Param("filter") WmsReceiveTask filter);
}
