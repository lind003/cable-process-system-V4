package com.cableprocesssystem.config;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.read.listener.ReadListener;
import com.cableprocesssystem.infrastructure.excel.ExcelDataListener;
import com.cableprocesssystem.infrastructure.excel.ExcelRowConverter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class ExcelConfig {

    private final ExcelRowConverter excelRowConverter;

    @Bean
    public ReadListener<?> excelDataListener() {
        return new ExcelDataListener(excelRowConverter);
    }
}