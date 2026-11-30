package com.cableprocesssystem.service.extraction;

import com.cableprocesssystem.domain.dto.ExcelRowData;
import com.cableprocesssystem.domain.vo.ParameterValue;
import com.cableprocesssystem.infrastructure.reader.DataReader;
import lombok.extern.slf4j.Slf4j;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

//工艺参数数据提取器
//提取工艺参数数据。通过桥接的DataReader 支持多种数据源
@Slf4j
public class ProcessDataExtractor extends DataExtractor<ParameterValue>{

    private final ExtractionContext extractionContext;

    public ProcessDataExtractor(DataReader dataReader,ExtractionContext extractionContext) {
        super(dataReader);
        this.extractionContext = extractionContext;
    }

    @Override
    public List<ParameterValue> extract(InputStream inputStream, String fileName){
        List<ParameterValue> results =new ArrayList<>();

        //1、通过桥接的DataReader读取原始数据
        List<ExcelRowData> rows = readData(inputStream,fileName);

        if(rows.isEmpty()){
            log.warn("未读取到任何数据");
            return results;
        }

        //2、提取工艺参数
        for (ExcelRowData row:rows){
            ParameterValue param = extractionContext.extractParameter(row);
            if(param != null){
                results.add(param);
                log.debug("提取参数: {} = {}", param.getParamName(), param.getRawValue());
            }
        }

        log.info("从 [{}] 数据源提取了 {} 个工艺参数", getDataSourceType(), results.size());
        return results;
    }
}
