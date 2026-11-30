package com.cableprocesssystem.config;

import com.cableprocesssystem.infrastructure.reader.DataReader;
import com.cableprocesssystem.infrastructure.reader.ExcelDataReader;
import com.cableprocesssystem.service.extraction.ExtractionContext;
import com.cableprocesssystem.service.extraction.ProcessDataExtractor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

//桥接模式配置类
//配置数据读取器与数据读取器的桥接关系
@Slf4j
@Configuration
@RequiredArgsConstructor
public class BridgeConfig {

    private final ExcelDataReader excelDataReader;
    private final ExtractionContext extractionContext;

    //默认的工艺参数提取器（使用Excel读取器）
    @Bean
    @Primary
    public ProcessDataExtractor processDataExtractor() {
        log.info("初始化工艺参数数据提取器，数据源类型: {}", excelDataReader.getDataSourceType());
        return new ProcessDataExtractor(excelDataReader, extractionContext);
    }

    /**
     * 如果需要切换到其他数据源，创建新的 Bean：
     *
     * @Bean
     * public ProcessDataExtractor csvProcessDataExtractor(CsvDataReader csvDataReader) {
     *     return new ProcessDataExtractor(csvDataReader, extractionContext);
     * }
     */
}
