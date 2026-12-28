package org.jeecg.modules.wms.inorder.entity;

import java.io.Serializable;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonSetter;
import org.jeecg.common.aspect.annotation.Dict;
import java.math.BigDecimal;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.experimental.Accessors;
import com.fasterxml.jackson.annotation.JsonFormat;
import org.springframework.format.annotation.DateTimeFormat;
import org.jeecgframework.poi.excel.annotation.Excel;
import java.util.Date;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "入库单明细")
@Data
@Accessors(chain = true)
@TableName("wms_stock_in_order_items")
public class WmsStockInOrderItems implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    @Schema(description = "主键")
    private String id;

    @Schema(description = "创建人")
    private String createBy;

    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "创建日期")
    private Date createTime;

    @Schema(description = "更新人")
    private String updateBy;

    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "更新日期")
    private Date updateTime;

    @Schema(description = "所属部门")
    private String sysOrgCode;

    @Schema(description = "入库单id")
    private String orderId;

    @Excel(name = "商品id", width = 15)
    @Schema(description = "商品id")
    private String productId;

    @Excel(name = "采购数量", width = 15)
    @Schema(description = "采购数量")
    private Integer expectedQuantity;

    @Excel(name = "实际收货数量", width = 15)
    @Schema(description = "实际收货数量")
    private Integer receivedQuantity;

    @Excel(name = "上架数量", width = 15)
    @Schema(description = "上架数量")
    private Integer shelvedQuantity;

    @Excel(name = "不良品数量", width = 15)
    @Schema(description = "不良品数量")
    private Integer defectiveQuantity;

    @Excel(name = "备注", width = 15)
    @Schema(description = "备注")
    private String remarks;

    @Excel(name = "状态", width = 15)
    @Schema(description = "状态")
    @Dict(dicCode = "asn_item_status")
    private String status;

    @TableField(exist = false)
    private String productName;

    @TableField(exist = false)
    private String productCode;

    // JSON 小数不能由 Jackson 静默截断成另一笔采购数量。
    @JsonSetter("expectedQuantity")
    public void readExpectedQuantity(BigDecimal value) {
        try {
            this.expectedQuantity = value == null ? null : value.intValueExact();
        } catch (ArithmeticException invalidQuantity) {
            // 交给业务层与空值、负数一起校验，返回统一的中文提示。
            this.expectedQuantity = null;
        }
    }
}
