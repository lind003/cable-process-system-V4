package com.cableprocesssystem.service.extraction;

import com.cableprocesssystem.domain.dto.ExcelRowData;
import com.cableprocesssystem.domain.vo.ParameterValue;
import com.cableprocesssystem.infrastructure.reader.DataReader;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.InputStream;
import java.util.List;

//数据提取器抽象类
//解析桥接模式的抽象部分，通过组合DataReader实现数据源解耦
@Slf4j
@RequiredArgsConstructor
public abstract class DataExtractor<T> {

    //桥接的数据读取器
    protected final DataReader dataReader;

    //提取数据
    public abstract List<T> extract(InputStream inputStream,String fileName);

    //获取数据源类型
    public String getDataSourceType(){
        return dataReader.getDataSourceType();
    }

    //检查数据源是否支持该文件
    public boolean supports(String fileName){
        return dataReader.supports(fileName);
    }

    //预处理原始数据
    protected List<ExcelRowData> readData(InputStream inputStream,String fileName){
        log.info("使用数据读取器[{}] 读取文件：{}",dataReader.getDataSourceType(),fileName);
        return dataReader.read(inputStream,fileName);
    }
}
