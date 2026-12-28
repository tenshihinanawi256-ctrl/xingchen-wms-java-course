package org.jeecg.modules.wms.inorder.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.jeecg.modules.wms.inorder.entity.WmsStockInOrders;
import org.jeecg.modules.wms.inorder.vo.WmsStockInOrdersPage;

import java.util.Collection;
import java.util.List;

public interface IWmsStockInOrdersService extends IService<WmsStockInOrders> {
    WmsStockInOrders add(WmsStockInOrdersPage page);

    void importOrders(List<WmsStockInOrdersPage> pages);

    void updateMain(WmsStockInOrdersPage page);

    void delBatchMain(Collection<String> ids);

    void submitAudit(String id);

    void audit(String id, String status);
}
