package com.cableprocesssystem.service.cleaning.cleaners;

import com.cableprocesssystem.domain.vo.ParameterValue;
import com.cableprocesssystem.service.cleaning.AbstractDataCleaner;
import com.cableprocesssystem.service.validation.QualityLogService;
import com.cableprocesssystem.utils.StringUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

//缺失值清洗器
@Slf4j
@Component
@RequiredArgsConstructor
public class MissingValueCleaner extends AbstractDataCleaner {
    private final QualityLogService qualityLogService;

    @Override
    public ParameterValue clean(ParameterValue parameter) {
        // 使用工具类判断空值
        if (StringUtils.isNullOrEmpty(parameter.getRawValue()) || parameter.getNumericValue() == null) {
            parameter.setValid(false);
            parameter.setValidationMessage("缺失值");

            qualityLogService.logMissingValue(parameter);
            log.warn("发现缺失值: {}", parameter.getParamName());
        }
        return parameter;
    }
}
