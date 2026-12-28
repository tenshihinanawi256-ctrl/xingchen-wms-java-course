package org.jeecg.modules.wms.inorder.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import org.jeecg.modules.wms.inorder.entity.WmsStockInOrderItems;
import org.jeecg.modules.wms.inorder.entity.WmsStockInOrders;
import org.jeecgframework.poi.excel.annotation.ExcelCollection;

import java.util.List;

/** 一次表单请求包含一张主单和零到多条明细。此处的 Page 指表单，和分页查询无关。 */
@Getter
@Setter
@Schema(description = "入库单及商品明细")
public class WmsStockInOrdersPage extends WmsStockInOrders {
    private static final long serialVersionUID = 1L;

    @ExcelCollection(name = "入库单明细", orderNum = "100")
    @Schema(description = "入库单明细")
    private List<WmsStockInOrderItems> wmsStockInOrderItemsList;
}
