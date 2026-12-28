package org.jeecg.modules.wms.inorder.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.experimental.Accessors;
import org.jeecg.common.aspect.annotation.Dict;

import java.util.Date;

/** 共用任务表中，收货派单和查询涉及的字段。 */
@Data
@Accessors(chain = true)
@TableName("wms_tasks")
public class WmsReceiveTask {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    private String taskNumber;
    @Dict(dicCode = "task_type")
    private String taskType;
    @Dict(dicCode = "task_status")
    private String taskStatus;
    private String stockInOrderId;
    private String stockInOrderItemId;
    private String targetWarehouseId;
    private String productId;
    private Integer quantity;
    private Integer completedQuantity;
    private String operator;
    private Integer tenantId;
    private String createBy;
    private Date createTime;
    private String sysOrgCode;

    @TableField(exist = false)
    private String stockInOrderNumber;
    @TableField(exist = false)
    private String warehouseName;
    @TableField(exist = false)
    private String ownerName;
    @TableField(exist = false)
    private String productName;
    @TableField(exist = false)
    private String operatorName;
}
