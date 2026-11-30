package com.cableprocesssystem.domain.vo;

import com.cableprocesssystem.domain.enums.ParamType;
import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;

//工艺参数值对象
@Data
@Builder
public class ParameterValue {

    private ParamType paramType;      // 参数类型枚举
    private String paramName;         // 参数名称
    private String unit;              // 单位
    private String rawValue;          // 原始值
    private BigDecimal numericValue;  // 数值
    private boolean isValid;          // 是否有效
    private String validationMessage; // 验证消息
}
