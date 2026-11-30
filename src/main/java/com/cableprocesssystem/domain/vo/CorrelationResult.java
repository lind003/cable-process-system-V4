package com.cableprocesssystem.domain.vo;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;

/**
 * Pearson相关性分析结果VO
 * 用于8x10关联分析表展示
 */
@Data
@Builder
public class CorrelationResult {

    private String processParam;           // 工艺参数名（如：缆芯外径）
    private String processParamCode;        // 工艺参数代码（如：254）
    private String qualityParam;           // 品质检验参数名（如：护套厚度1）
    private BigDecimal pearsonCoefficient; // Pearson相关系数 [-1, 1]
    private BigDecimal pValue;             // P值（显著性检验）
    private Integer sampleCount;           // 样本数量
    private String correlationStrength;    // 相关强度描述

    /**
     * 根据相关系数判断相关强度
     */
    public static String interpretStrength(double coefficient) {
        double abs = Math.abs(coefficient);
        String direction = coefficient > 0 ? "正相关" : "负相关";

        if (abs >= 0.9) return "极强" + direction;
        if (abs >= 0.7) return "强" + direction;
        if (abs >= 0.5) return "中等" + direction;
        if (abs >= 0.3) return "弱" + direction;
        if (abs >= 0.1) return "极弱" + direction;
        return "无相关";
    }
}