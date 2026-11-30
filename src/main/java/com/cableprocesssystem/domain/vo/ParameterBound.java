package com.cableprocesssystem.domain.vo;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;

@Data
@Builder
public class ParameterBound {
    private BigDecimal lowerBound;     // 定量参数下界
    private BigDecimal upperBound;     // 定量参数上界
    private boolean isQuantitative;    // 是否定量参数
    private String qualitativeValue;   // 定性参数值
    private String rawExpression;      // 原始表达式
}