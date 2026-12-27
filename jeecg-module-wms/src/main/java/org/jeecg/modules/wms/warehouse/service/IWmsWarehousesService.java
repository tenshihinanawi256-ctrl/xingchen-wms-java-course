package org.jeecg.modules.wms.warehouse.service;

import org.jeecg.modules.wms.warehouse.entity.WmsWarehouses;
import com.baomidou.mybatisplus.extension.service.IService;

public interface IWmsWarehousesService extends IService<WmsWarehouses> {

    /** 新增仓库，初始状态由服务端决定。 */
    void add(WmsWarehouses warehouse);

    /** 编辑仓库资料，不改变启禁用状态。 */
    void edit(WmsWarehouses warehouse);

    /** 创建或禁用状态的仓库可以启用。 */
    void enable(String id);

    /** 只有已启用的仓库可以禁用。 */
    void disable(String id);
}
