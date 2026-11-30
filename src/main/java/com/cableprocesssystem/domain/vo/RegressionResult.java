package com.cableprocesssystem.domain.vo;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 回归预测模型结果VO
 */
@Data
@Builder
public class RegressionResult {

    private String targetParam;            // 预测目标参数
    private String algorithm;              // 算法名称（如：RandomForest）
    private List<String> features;         // 输入特征列表
    private Integer trainSampleCount;      // 训练样本数
    private Integer testSampleCount;       // 测试样本数

    // 回归评估指标
    private BigDecimal r2Score;            // R²决定系数
    private BigDecimal mse;               // 均方误差
    private BigDecimal rmse;              // 均方根误差
    private BigDecimal mae;               // 平均绝对误差

    // 分类评估指标（用于判断预测是否合格）
    private BigDecimal precision;          // 精确率
    private BigDecimal recall;           // 召回率

    private String modelPath;              // 模型文件路径
    private Boolean isActive;              // 是否激活

    // 特征重要性
    private Map<String, BigDecimal> featureImportance;
}