package com.cableprocesssystem.service.cleaning.cleaners;

import com.cableprocesssystem.domain.vo.ParameterValue;
import com.cableprocesssystem.service.cleaning.AbstractDataCleaner;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

//单位标准化清洗器
@Slf4j
@Component
public class UnitNormalizerCleaner extends AbstractDataCleaner {

    @Override
    public ParameterValue clean(ParameterValue parameter) {
        // 单位已经在提取时标准化，这里可以添加额外的单位转换逻辑
        // 例如：rpm 和 转/分 的统一
        return parameter;
    }
}
