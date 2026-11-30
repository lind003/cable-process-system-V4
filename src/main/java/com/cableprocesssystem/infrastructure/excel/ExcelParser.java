package com.cableprocesssystem.infrastructure.excel;

import com.alibaba.excel.EasyExcel;
import com.cableprocesssystem.domain.dto.ExcelRowData;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class ExcelParser {

    private final ExcelRowConverter excelRowConverter;

    /**
     * 解析Excel文件，返回聚合后的批次数据
     */
    public List<Map<String, Object>> parseToBatchData(InputStream inputStream, String fileName) {
        ExcelDataListener listener = new ExcelDataListener(excelRowConverter);

        EasyExcel.read(inputStream)
                .sheet()
                .headRowNumber(1)
                .registerReadListener(listener)
                .doRead();

        return listener.getBatchDataList();
    }
    /**
     * 解析Excel文件，返回原始行数据（如果需要）
     * @deprecated 建议使用 parseToBatchData 方法，直接获取聚合后的批次数据
     */
    @Deprecated
    public List<ExcelRowData> parse(InputStream inputStream, String fileName) {
        log.warn("parse方法已废弃，建议使用parseToBatchData方法");

        ExcelDataListener listener = new ExcelDataListener(excelRowConverter);

        // 修改监听器以返回原始数据（需要修改ExcelDataListener添加getDataList方法）
        // 临时返回空列表
        return new ArrayList<>();
    }

}