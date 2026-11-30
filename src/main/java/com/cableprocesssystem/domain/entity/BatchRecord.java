package com.cableprocesssystem.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

//批次记录实体（聚合根）
@Data
@TableName("batch_records")
public class BatchRecord {

    @TableId(type = IdType.AUTO)
    private Long batchId;

    private String batchNo;

    private String materialId;

    private String deviceName;

    private String processType;

    private String produceMode;

    private LocalDateTime produceDate;

    private String shift;

    private BigDecimal quantity;

    private Integer fiberCount;

    private Boolean isRewind;
    private String operator;          // 操机手
    private String remark;            // 备注信息

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    @TableField(select = false)
    private Integer deleted;
}
