package com.cableprocesssystem.infrastructure.reader;

import com.cableprocesssystem.domain.dto.ExcelRowData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

//CSV数据读取器
//为未来扩展预留
//启用方式：配置 csv.reader.enabled=true
@Slf4j
@ConditionalOnProperty(name = "csv.reader.enabled", havingValue = "true", matchIfMissing = false)
public class CsvDataReader implements DataReader {

    @Override
    public List<ExcelRowData> read(InputStream inputStream,String fileName) {

        //todo:实现CSV读取逻辑
        log.info("CSV数据读取");
        return List.of();
    }

    @Override
    public String getDataSourceType(){
        return "CSV";
    }

    @Override
    public boolean supports(String fileName){
        return fileName != null && fileName.endsWith(".csv");
    }
}
