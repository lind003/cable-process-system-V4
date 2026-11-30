package com.cableprocesssystem.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("correlation_analysis")
public class CorrelationAnalysis {

    @TableId(type = IdType.AUTO)
    private Long analysisId;

    private String materialId;              // 物料品号（NULL表示所有物料）
    private String processParam;            // 工艺参数名
    private String qualityParam;            // 品质检验参数名
    private BigDecimal pearsonCoefficient;  // Pearson相关系数
    private BigDecimal pValue;            // P值
    private Integer sampleCount;          // 样本数量
    private String correlationStrength;     // 相关强度
    private String analysisType;          // 分析类型

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}