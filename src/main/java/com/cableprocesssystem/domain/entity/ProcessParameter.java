package com.cableprocesssystem.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

//工艺参数实体
@Data
@TableName("process_parameters")
public class ProcessParameter {

    @TableId(type = IdType.AUTO)
    private Long paramId;

    private Long batchId;

    private String paramCode;

    private String paramName;

    private BigDecimal paramValue;

    private String unit;

    private String rawValue;

    private Boolean isValid;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableLogic
    @TableField(select = false)
    private Integer deleted;
}
