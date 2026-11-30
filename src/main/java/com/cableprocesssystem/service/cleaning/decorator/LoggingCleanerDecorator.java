package com.cableprocesssystem.service.cleaning.decorator;

import com.cableprocesssystem.domain.vo.ParameterValue;
import com.cableprocesssystem.service.cleaning.DataCleaner;
import lombok.extern.slf4j.Slf4j;

/**
 * 日志记录装饰器
 * 作用：为清洗器添加详细的日志记录功能
 */
@Slf4j
public class LoggingCleanerDecorator extends DataCleanerDecorator {

    public LoggingCleanerDecorator(DataCleaner wrapped) {
        super(wrapped);
    }

    @Override
    public ParameterValue handle(ParameterValue parameter) {
        long startTime = System.currentTimeMillis();
        String paramName = parameter.getParamName();
        String rawValue = parameter.getRawValue();

        log.info("🔧 [清洗开始] 参数: {}, 原始值: {}", paramName, rawValue);

        ParameterValue result = super.handle(parameter);

        long duration = System.currentTimeMillis() - startTime;
        log.info("[清洗完成] 参数: {}, 是否有效: {}, 耗时: {}ms, 消息: {}",
                paramName, result.isValid(), duration, result.getValidationMessage());

        return result;
    }
}