package com.cableprocesssystem.service.extraction;

import com.cableprocesssystem.domain.dto.ExcelRowData;
import com.cableprocesssystem.domain.vo.ParameterValue;

//数据提取策略解耦
public interface ExtractionStrategy {

    //是否能处理该行数据
    boolean canExtract(ExcelRowData rowData);

    //提取参数
    ParameterValue extract(ExcelRowData rowData);

    //获取参数类型编码
    String getParamCode();
}
