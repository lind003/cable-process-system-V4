package com.cableprocesssystem.service.extraction.strategies;

import com.cableprocesssystem.config.ParamMappingConfig;
import com.cableprocesssystem.domain.dto.ExcelRowData;
import com.cableprocesssystem.domain.enums.ParamType;
import com.cableprocesssystem.utils.NumberUtils;
import com.cableprocesssystem.utils.StringUtils;
import com.cableprocesssystem.domain.vo.ParameterValue;
import com.cableprocesssystem.service.extraction.ExtractionStrategy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;

//抽象提取策略
@Slf4j
@RequiredArgsConstructor
public abstract class AbstractExtractionStrategy implements ExtractionStrategy {
    protected final ParamMappingConfig paramMappingConfig;

    //解析数值
    protected BigDecimal parseNumeric(String value) {
        // 使用工具类判断空值
        if (StringUtils.isNullOrEmpty(value)) {
            return null;
        }
        // 使用工具类解析数值
        return NumberUtils.parseBigDecimal(value);
    }

    //创建参数值对象
    protected ParameterValue createParameterValue(ParamType type, String rawValue, BigDecimal value){
        ParamMappingConfig.ParamDefinition def = paramMappingConfig.getDefinition(type.getCode());

        boolean isValid = value !=null && value.compareTo(BigDecimal.valueOf(def.getMinValue()))>=0 && value.compareTo(BigDecimal.valueOf(def.getMaxValue()))<=0;

        return ParameterValue.builder()
                .paramType(type)
                .paramName(type.getName())
                .unit(type.getUnit())
                .rawValue(rawValue)
                .numericValue(value)
                .isValid(isValid)
                .build();
    }
}
