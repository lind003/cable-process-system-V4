package com.cableprocesssystem.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("regression_models")
public class RegressionModel {

    @TableId(type = IdType.AUTO)
    private Long modelId;

    private String targetParam;            // 预测目标参数
    private String algorithm;              // 算法名称
    private String modelFilePath;          // 模型文件路径
    private String featureList;            // 输入特征列表(JSON)
    private Integer trainSampleCount;      // 训练样本数
    private Integer testSampleCount;       // 测试样本数
    private BigDecimal r2Score;            // R²
    private BigDecimal mse;               // MSE
    private BigDecimal rmse;              // RMSE
    private BigDecimal mae;               // MAE
    private BigDecimal precision;          // 精确率
    private BigDecimal recall;             // 召回率
    private Integer isActive;             // 是否激活

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}