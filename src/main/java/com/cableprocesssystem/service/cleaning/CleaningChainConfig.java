package com.cableprocesssystem.service.cleaning;

import com.cableprocesssystem.service.cleaning.cleaners.MissingValueCleaner;
import com.cableprocesssystem.service.cleaning.cleaners.RangeValidatorCleaner;
import com.cableprocesssystem.service.cleaning.cleaners.UnitNormalizerCleaner;
import com.cableprocesssystem.service.cleaning.decorator.LoggingCleanerDecorator;
import com.cableprocesssystem.service.cleaning.decorator.PerformanceMonitorDecorator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

//清洗链配置,支持装饰器模式
@Slf4j
@Configuration
@RequiredArgsConstructor
public class CleaningChainConfig {

    private final MissingValueCleaner missingValueCleaner;
    private final RangeValidatorCleaner rangeValidatorCleaner;
    private final UnitNormalizerCleaner unitNormalizerCleaner;

    //构建基础清洗链（无装饰器）
    //顺序：缺失值处理 -> 范围校验 -> 单位标准化
    private DataCleaner buildBaseChain(){
        missingValueCleaner.setNext(rangeValidatorCleaner).setNext(unitNormalizerCleaner);
        return missingValueCleaner;
    }

    //基础清洗链（默认）
    @Bean
    @Primary
    public DataCleaner BasicCleaningChain(){
        log.info("初始化基础清洗链（无装饰器）");
        return buildBaseChain();
    }

    //带日志记录的清洗链
    //通过配置 spring.profiles.active=dev 或 setting.enableLogging=true 启用
    @Bean
    @ConditionalOnProperty(name = "cleaning.logging.enabled", havingValue = "true", matchIfMissing = false)
    public DataCleaner loggingCleaningChain(){
        log.info("初始化日志清洗链（带日志装饰器）");
        DataCleaner baseChain = buildBaseChain();
        return new LoggingCleanerDecorator(baseChain);
    }

    //带性能监控的清洗链
    //通过配置cleaning.monitor.enabled=true启用
    @Bean
    @ConditionalOnProperty(name = "cleaning.monitor.enabled", havingValue = "true", matchIfMissing = false)
    public DataCleaner monitoredCleaningChain(){
        log.info("初始化性能监控清洗链（带监控装饰器）");
        DataCleaner baseChain = buildBaseChain();
        return new PerformanceMonitorDecorator(baseChain);
    }

    //全功能清洗链（日志+监控）
    @Bean
    @ConditionalOnProperty(name = "cleaning.full.enabled", havingValue = "true", matchIfMissing = false)
    public DataCleaner fullFeatureCleaningChain(){
        log.info("初始化全功能清洗链（日志+监听装饰器）");
        DataCleaner baseChain = buildBaseChain();
        //从内到外嵌套使用装饰器
        DataCleaner withMonitor = new PerformanceMonitorDecorator(baseChain);
        DataCleaner withLogging = new LoggingCleanerDecorator(withMonitor);
        return withLogging;
    }

}
