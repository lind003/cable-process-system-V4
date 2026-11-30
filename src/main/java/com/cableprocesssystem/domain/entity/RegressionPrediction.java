package com.cableprocesssystem.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("regression_predictions")
public class RegressionPrediction {

    @TableId(type = IdType.AUTO)
    private Long predictionId;

    private Long modelId;                  // 关联模型ID
    private String batchNo;                // 批号
    private String materialId;             // 物料品号
    private BigDecimal actualValue;       // 实际值
    private BigDecimal predictedValue;    // 预测值
    private BigDecimal residual;          // 残差
    private Boolean isOk;                 // 预测是否正确
    private String inputFeatures;          // 输入特征值(JSON)

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}