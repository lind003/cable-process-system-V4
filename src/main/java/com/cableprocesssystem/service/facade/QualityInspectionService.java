package com.cableprocesssystem.service.facade;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.context.AnalysisContext;
import com.cableprocesssystem.domain.entity.QualityInspection;
import com.cableprocesssystem.domain.vo.ParameterBound;
import com.cableprocesssystem.repository.QualityInspectionRepository;
import com.cableprocesssystem.service.extraction.UniversalInspectionParser;
import com.cableprocesssystem.service.validation.IsOKValidatorService;
import com.cableprocesssystem.utils.DateUtils;
import lombok.RequiredArgsConstructor;
import lombok.Builder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class QualityInspectionService {

    private final QualityInspectionRepository inspectionRepository;
    private final IsOKValidatorService validatorService;
    private final UniversalInspectionParser parser;
    /**
     * 导入品质检验Excel,自动解析参数并验证IsOK
     */
    @Transactional
    public ImportResult importQualityInspection(InputStream inputStream, String fileName) {
        List<QualityInspection> inspections = new ArrayList<>();
        List<QualityInspection> invalidRecords = new ArrayList<>();

        // 使用EasyExcel监听器读取
        EasyExcel.read(inputStream, new QualityInspectionListener(inspections))
                .sheet()
                .headRowNumber(0)
                .doRead();
        log.info("读取到 {} 条品质检验记录", inspections.size());

        // 解析每个记录的检验参数，并验证IsOK
        for (QualityInspection inspection : inspections) {
            // 1. 解析检验参数
            parseCheckParam(inspection);

            // 2. 验证IsOK
            IsOKValidatorService.ValidationResult result =
                    validatorService.validateIsOK(inspection);

            if (!result.isValid()) {
                inspection.setIsOkCalculated(null);
                inspection.setValidationError(String.join("; ", result.getErrors()));
                invalidRecords.add(inspection);
                log.warn("IsOK验证失败: batchNo={}, checkItem={}, error={}",
                        inspection.getBatchNo(), inspection.getCheckItem(), result.getErrors());
            } else {
                inspection.setIsOkCalculated(inspection.getIsOk());
                inspection.setValidationError(null);
            }

            // 保存到数据库
            inspectionRepository.insert(inspection);
        }

        return ImportResult.builder()
                .totalCount(inspections.size())
                .invalidCount(invalidRecords.size())
                .invalidRecords(invalidRecords)
                .build();
    }
    /**
     * 解析检验参数，提取上下界或定性值
     */
    private void parseCheckParam(QualityInspection inspection) {
        String checkParam = inspection.getCheckParam();
        if (checkParam == null || checkParam.trim().isEmpty()) {
            return;
        }

        ParameterBound bound = parser.parse(checkParam);
        if (bound != null) {
            inspection.setIsQuantitative(bound.isQuantitative());
            inspection.setLowerBound(bound.getLowerBound());
            inspection.setUpperBound(bound.getUpperBound());
            inspection.setQualitativeValue(bound.getQualitativeValue());
        }
    }

    /**
     * 获取指定物料品号的所有质检记录
     */
    public List<QualityInspection> getByMaterialId(String materialId) {
        return inspectionRepository.findByMaterialId(materialId);
    }

    /**
     * 获取存在IsOK错误的记录
     */
    public List<QualityInspection> getInvalidIsOKRecords() {
        // 查询validation_error不为空的记录
        // 实际使用时可以用LambdaQueryWrapper
        return new ArrayList<>();
    }

    // 内部监听器类
    private static class QualityInspectionListener extends com.alibaba.excel.event.AnalysisEventListener<Map<Integer, String>> {
        private final List<QualityInspection> result;
        private boolean isFirstRow = true;
        // 列索引映射（列名 -> 列索引）
        private Map<String, Integer> columnIndexMap = new HashMap<>();

        // 预期的列名列表（精确匹配）
        private static final String[] EXPECTED_HEADERS = {
                "批号", "工单号", "物料品名", "物料描述", "物料规格",
                "生产日期", "检查项目", "标准参数", "检验参数(标准参数为数字时无需填写)",
                "设备名称", "IsOK", "检验值", "生产订单编号"
        };

        public QualityInspectionListener(List<QualityInspection> result) {
            this.result = result;
        }

        @Override
        public void invoke(Map<Integer, String> row, AnalysisContext context) {
            if (isFirstRow) {
                //解析表头，建立列名和索引的映射
                for(Map.Entry<Integer,String> entry : row.entrySet()) {
                    Integer index = entry.getKey();
                    String headerValue = entry.getValue();
                    if(headerValue !=null){
                        //精确匹配的列名
                        for(String expected : EXPECTED_HEADERS){
                            if(expected.equals(headerValue.trim())){
                                columnIndexMap.put(headerValue,index);
                                log.debug("映射列: {} -> 索引 {}", expected, index);

                                break;
                            }
                        }
                        //兼容“检验参数”的简写
                        if(headerValue.trim().equals("检验参数")){
                            columnIndexMap.put("检验参数(标准参数为数字时无需填写)", index);
                        }
                    }
                }
                isFirstRow = false;
                log.info("品质数据列映射完成，共 {} 列", columnIndexMap.size());
                return;
            }

            // 解析每一行数据
            QualityInspection inspection = parseRow(row);
            if (inspection != null && inspection.getBatchNo() != null) {
                result.add(inspection);
            }
        }

        private QualityInspection parseRow(Map<Integer, String> row) {
            try {
                QualityInspection qi = new QualityInspection();

                // 使用列索引直接获取值
                qi.setBatchNo(getValue(row, "批号"));
                qi.setWorkOrderNo(getValue(row, "工单号"));
                qi.setMaterialId(getValue(row, "物料品名"));
                qi.setMaterialDesc(getValue(row, "物料描述"));
                qi.setSpecModel(getValue(row, "物料规格"));
                qi.setProduceDate(parseDate(getValue(row, "生产日期")));
                qi.setCheckItem(getValue(row, "检查项目"));
                qi.setStandardParam(getValue(row, "标准参数"));
                qi.setCheckParam(getValue(row, "检验参数(标准参数为数字时无需填写)"));
                qi.setDeviceName(getValue(row, "设备名称"));
                qi.setIsOk(parseBoolean(getValue(row, "IsOK")));
                qi.setInspectionValue(getValue(row, "检验值"));
                qi.setOrderNo(getValue(row, "生产订单编号"));

                return qi;
            } catch (Exception e) {
                log.warn("解析行失败: {}", e.getMessage());
                return null;
            }
        }

        private String getValue(Map<Integer, String> row, String header) {
            Integer index = columnIndexMap.get(header);
            if (index == null) return null;
            String value = row.get(index);
            return (value != null && !value.trim().isEmpty()) ? value.trim() : null;
        }

        private LocalDate parseDate(String value) {
            return DateUtils.parseDate(value);
        }

        private Boolean parseBoolean(String value) {
            if (value == null) return false;
            return "true".equalsIgnoreCase(value) ||
                    "True".equals(value) ||
                    "TRUE".equals(value) ||
                    "1".equals(value);
        }

        @Override
        public void doAfterAllAnalysed(AnalysisContext context) {
            log.info("品质检验Excel解析完成，共 {} 条", result.size());
        }
    }
    @lombok.Data
    @lombok.Builder
    public static class ImportResult {
        private int totalCount;
        private int invalidCount;
        private List<QualityInspection> invalidRecords;
    }
}