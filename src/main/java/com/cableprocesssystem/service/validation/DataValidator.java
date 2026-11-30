package com.cableprocesssystem.service.validation;

import com.cableprocesssystem.config.ParamMappingConfig;
import com.cableprocesssystem.domain.dto.ExcelRowData;
import com.cableprocesssystem.domain.entity.BatchRecord;
import com.cableprocesssystem.domain.vo.ParameterValue;
import com.cableprocesssystem.repository.BatchRecordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DataValidator {

    private final BatchRecordRepository batchRecordRepository;
    private final ParamMappingConfig paramMappingConfig;

    /**
     * 验证批次是否重复
     */
    public boolean isDuplicateBatch(String batchNo) {
        return batchRecordRepository.existsByBatchNo(batchNo);
    }

    /**
     * 验证8个参数是否齐全
     */
    public List<String> validateParametersComplete(Set<String> existingParamCodes) {
        Set<String> requiredCodes = Set.of("254", "256", "262", "263", "265", "267", "257", "258");
        return requiredCodes.stream()
                .filter(code -> !existingParamCodes.contains(code))
                .collect(Collectors.toList());
    }

    /**
     * 验证Excel行数据的有效性
     */
    public List<String> validateExcelRow(ExcelRowData rowData) {
        List<String> errors = new ArrayList<>();

        if (rowData.getBatchNo() == null || rowData.getBatchNo().trim().isEmpty()) {
            errors.add("批号不能为空");
        }

        if (rowData.getMaterialId() == null || rowData.getMaterialId().trim().isEmpty()) {
            errors.add("物料品号不能为空");
        }

        if (rowData.getProjectCode() == null || rowData.getProjectCode().trim().isEmpty()) {
            errors.add("项目编号不能为空");
        }

        return errors;
    }

    /**
     * 验证参数值是否在合法范围内
     */
    public boolean isValidRange(String paramCode, BigDecimal value) {
        if (value == null) {
            return false;
        }
        ParamMappingConfig.ParamDefinition def = paramMappingConfig.getDefinition(paramCode);
        if (def == null) {
            return false;
        }
        BigDecimal min = BigDecimal.valueOf(def.getMinValue());
        BigDecimal max = BigDecimal.valueOf(def.getMaxValue());
        return value.compareTo(min) >= 0 && value.compareTo(max) <= 0;
    }

    /**
     * 验证参数值（重载版本）
     */
    public boolean isValidRange(ParameterValue parameter) {
        if (parameter.getNumericValue() == null) {
            return false;
        }
        return isValidRange(parameter.getParamType().getCode(), parameter.getNumericValue());
    }

    /**
     * 验证批次日期是否有效
     */
    public boolean isValidProduceDate(String dateStr) {
        if (dateStr == null || dateStr.trim().isEmpty()) {
            return false;
        }
        // 简单的格式验证
        return dateStr.matches("\\d{4}-\\d{1,2}-\\d{1,2}\\s+\\d{1,2}:\\d{1,2}");
    }
}