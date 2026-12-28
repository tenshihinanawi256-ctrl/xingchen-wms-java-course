package org.jeecg.modules.wms.inorder.entity;

import java.io.Serializable;
import java.util.Date;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.experimental.Accessors;
import com.fasterxml.jackson.annotation.JsonFormat;
import org.springframework.format.annotation.DateTimeFormat;
import org.jeecgframework.poi.excel.annotation.Excel;
import org.jeecg.common.aspect.annotation.Dict;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "入库单主表")
@Data
@Accessors(chain = true)
@TableName("wms_stock_in_orders")
public class WmsStockInOrders implements Serializable {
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

    @Excel(name = "入库单号", width = 15)
    @Schema(description = "入库单号")
    private String orderNumber;

    @Excel(name = "入库类型", width = 15, dicCode = "asn_type")
    @Dict(dicCode = "asn_type")
    @Schema(description = "入库类型")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String orderType;

    @Excel(name = "来源单号", width = 15)
    @Schema(description = "来源单号")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String sourceNumber;

    @Excel(name = "货主ID", width = 15)
    @Schema(description = "货主ID")
    @Dict(dictTable = "wms_cargo_owners", dicText = "owner_name", dicCode = "id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String ownerId;

    @Excel(name = "预计到货时间", width = 20, format = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "预计到货时间")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Date expectedArrivalTime;

    @Excel(name = "状态", width = 15, dicCode = "asn_status")
    @Dict(dicCode = "asn_status")
    @Schema(description = "状态")
    private String status;

    @Excel(name = "备注", width = 15)
    @Schema(description = "备注")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String remarks;

    @Excel(name = "预期总数量(冗余字段)", width = 15)
    @Schema(description = "预期总数量(冗余字段)")
    private Integer totalExpectedQuantity;

    @Excel(name = "实际收货总量", width = 15)
    @Schema(description = "实际收货总量")
    private Integer totalReceivedQuantity;

    @Excel(name = "已上架总量", width = 15)
    @Schema(description = "已上架总量")
    private Integer totalShelvedQuantity;

    @Excel(name = "不良品总数量(冗余字段)", width = 15)
    @Schema(description = "不良品总数量(冗余字段)")
    private Integer totalDefectiveQuantity;

    @Excel(name = "仓库", width = 15)
    @Schema(description = "仓库")
    @Dict(dictTable = "wms_warehouses", dicText = "warehouse_name", dicCode = "id")
    private String warehouseId;
}
