package com.cableprocesssystem.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.cableprocesssystem.domain.enums.SeverityLevel;
import lombok.Data;
import java.time.LocalDateTime;

//数据质量实体
@Data
@TableName("quality_logs")
public class QualityLog {

    @TableId(type = IdType.AUTO)
    private Long logId;

    private Long batchId;

    private Long paramId;

    private String checkType;

    private SeverityLevel severityLevel;

    private String issueDesc;


    private String rawData;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
