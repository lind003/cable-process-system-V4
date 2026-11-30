package com.cableprocesssystem.infrastructure.reader;
import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.event.AnalysisEventListener;
import com.cableprocesssystem.domain.dto.ExcelRowData;
import com.cableprocesssystem.infrastructure.excel.ExcelRowConverter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

//Excel数据读取器实现
//处理Excel格式的数据读取
@Slf4j
@Component
@RequiredArgsConstructor
public class ExcelDataReader implements DataReader{

    private final ExcelRowConverter excelRowConverter;

    @Override
    public List<ExcelRowData> read(InputStream inputStream,String filename){
        List<ExcelRowData> result = new ArrayList<>();

        try{
            ExcelReadListener listener = new ExcelReadListener(excelRowConverter, result);

            EasyExcel.read(inputStream)
                    .sheet()
                    .headRowNumber(0)
                    .registerReadListener(listener)
                    .doRead();
            log.info("Excel读取完成: 共读取 {} 行数据", result.size());
        } catch (Exception e) {
            log.error("Excel读取失败: {}", e.getMessage(), e);
            throw new RuntimeException("Excel文件解析失败: " + e.getMessage(), e);
        }
        return result;
    }

    @Override
    public String getDataSourceType(){
        return "EXCEL";
    }

    @Override
    public boolean supports(String fileName){
        return fileName != null && fileName.endsWith(".xlsx") || fileName.endsWith(".xls");
    }

    //Excel 读取监听器
    @Slf4j
    private static class ExcelReadListener extends AnalysisEventListener<Map<Integer, String>> {
        private final ExcelRowConverter converter;
        private final List<ExcelRowData> result;
        private boolean isFirstRow = true;

        public ExcelReadListener(ExcelRowConverter converter, List<ExcelRowData> result) {
            this.converter = converter;
            this.result = result;
        }

        @Override
        public void invoke(Map<Integer, String> rowData, AnalysisContext context) {
            if(isFirstRow){
                converter.setHeaderMapping(rowData);
                isFirstRow = false;
                return;
            }

            ExcelRowData converted = converter.convertRow(rowData);
            if(converted != null && converted.getBatchNo() != null){
                result.add(converted);
            }
        }

        @Override
        public void doAfterAllAnalysed(AnalysisContext context) {
            log.debug("Excel行解析完成");
            converter.reset();
        }
    }
}
