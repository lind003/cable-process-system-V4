package com.cableprocesssystem.infrastructure.reader;

import com.cableprocesssystem.domain.dto.ExcelRowData;

import java.io.InputStream;
import java.util.List;

//数据读取器接口
//定义数据读取的抽象接口（桥接模式的实现部分）
public interface DataReader {
    //读取数据
    List<ExcelRowData> read(InputStream inputStream,String fileName);

    //读取数据源类型
    String getDataSourceType();

    //检查是否支持该文件格式
    boolean supports(String fileName);
}
