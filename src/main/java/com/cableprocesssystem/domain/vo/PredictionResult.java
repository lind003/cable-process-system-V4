package com.cableprocesssystem.domain.vo;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.util.Map;

/**
 * 单次预测结果VO
 */
@Data
@Builder
public class PredictionResult {

    private String batchNo;                // 批号
    private String materialId;             // 物料品号
    private String targetParam;           // 预测目标参数
    private BigDecimal actualValue;       // 实际值
    private BigDecimal predictedValue;    // 预测值
    private BigDecimal residual;          // 残差（实际值-预测值）
    private Boolean isAccurate;           // 是否在允许误差范围内
    private Map<String, BigDecimal> inputFeatures; // 输入特征值
}