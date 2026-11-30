package com.cableprocesssystem.service.cleaning.cleaners;

import com.cableprocesssystem.config.ParamMappingConfig;
import com.cableprocesssystem.domain.vo.ParameterValue;
import com.cableprocesssystem.service.cleaning.AbstractDataCleaner;
import com.cableprocesssystem.service.validation.QualityLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

//范围校验清洗器
@Slf4j
@Component
@RequiredArgsConstructor
public class RangeValidatorCleaner extends AbstractDataCleaner {

    private final ParamMappingConfig paramMappingConfig;
    private final QualityLogService qualityLogService;

    @Override
    public ParameterValue clean(ParameterValue parameter) {
        if (!parameter.isValid() || parameter.getNumericValue() == null) {
            return parameter;
        }

        ParamMappingConfig.ParamDefinition def =
                paramMappingConfig.getDefinition(parameter.getParamType().getCode());

        if (def == null) {
            log.warn("参数 [{}] 的配置定义未找到，跳过范围校验", parameter.getParamType().getCode());
            return parameter;
        }

        BigDecimal value = parameter.getNumericValue();
        BigDecimal min = BigDecimal.valueOf(def.getMinValue());
        BigDecimal max = BigDecimal.valueOf(def.getMaxValue());

        if (value.compareTo(min) < 0 || value.compareTo(max) > 0) {
            parameter.setValid(false);
            parameter.setValidationMessage(
                    String.format("超出范围 [%s, %s]", min, max));

            qualityLogService.logOutOfRange(parameter, min, max);

            log.warn("数值超出范围: {} = {} (范围: {} - {})",
                    parameter.getParamName(), value, min, max);
        }

        return parameter;
    }
}
