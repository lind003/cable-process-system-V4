// IsOKValidatorService.java
package com.cableprocesssystem.service.validation;

import com.cableprocesssystem.domain.entity.QualityInspection;
import com.cableprocesssystem.domain.vo.ParameterBound;
import com.cableprocesssystem.service.extraction.InspectionParameterParser;
import com.cableprocesssystem.service.extraction.UniversalInspectionParser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class IsOKValidatorService {

    private final UniversalInspectionParser parser;

    /**
     * 验证单个品质检验记录的IsOK是否正确
     * @return ValidationResult 包含是否有效和错误信息
     */
    public ValidationResult validateIsOK(QualityInspection inspection) {
        List<String> errors = new ArrayList<>();

        String checkParam = inspection.getCheckParam();
        String inspectionValue = inspection.getInspectionValue();
        Boolean originalIsOK = inspection.getIsOk();

        // 空值检查
        if (checkParam == null || checkParam.trim().isEmpty()) {
            errors.add("检验参数为空");
            return ValidationResult.fail(errors);
        }

        if (inspectionValue == null || inspectionValue.trim().isEmpty()) {
            errors.add("检验值为空");
            return ValidationResult.fail(errors);
        }

        // 解析检验参数
        ParameterBound bound = parser.parse(checkParam);
        if (bound == null) {
            errors.add("无法解析检验参数: " + checkParam);
            return ValidationResult.fail(errors);
        }

        // 计算正确的IsOK值
        Boolean calculatedIsOK = calculateIsOK(bound, inspectionValue);

        // 比较
        if (calculatedIsOK == null) {
            errors.add("无法计算IsOK值");
            return ValidationResult.fail(errors);
        }

        if (!calculatedIsOK.equals(originalIsOK)) {
            errors.add(String.format(
                    "IsOK错误: 原始值=%s, 正确值=%s, 检验参数='%s', 检验值='%s'",
                    originalIsOK, calculatedIsOK, checkParam, inspectionValue
            ));
            return ValidationResult.fail(errors);
        }

        return ValidationResult.success();
    }

    /**
     * 根据参数边界和检验值计算IsOK
     */
    private Boolean calculateIsOK(ParameterBound bound, String inspectionValue) {
        if (bound.isQuantitative()) {
            return calculateQuantitativeIsOK(bound, inspectionValue);
        } else {
            return calculateQualitativeIsOK(bound, inspectionValue);
        }
    }

    /**
     * 计算定量参数的IsOK
     */
    private Boolean calculateQuantitativeIsOK(ParameterBound bound, String inspectionValue) {
        try {
            // 处理检验值（可能是 "OK" 或数字）
            BigDecimal value;
            if ("OK".equalsIgnoreCase(inspectionValue.trim())) {
                // 对于定量参数，检验值应该是数字，如果是OK则可能有问题
                log.warn("定量参数检验值为OK，这可能有问题: {}", inspectionValue);
                return false;
            }

            // 处理Excel序列号格式的数值
            String cleanValue = inspectionValue.trim();
            // 移除可能的单位
            cleanValue = cleanValue.replaceAll("mm$", "").trim();
            value = new BigDecimal(cleanValue);

            // 检查边界
            boolean lowerOk = bound.getLowerBound() == null
                    || value.compareTo(bound.getLowerBound()) >= 0;
            boolean upperOk = bound.getUpperBound() == null
                    || value.compareTo(bound.getUpperBound()) <= 0;

            return lowerOk && upperOk;

        } catch (NumberFormatException e) {
            log.warn("检验值不是数字: {}, 错误: {}", inspectionValue, e.getMessage());
            return false;
        }
    }

    /**
     * 计算定性参数的IsOK
     * 定性参数：检验值应该是 "OK" 或与预期匹配
     */
    private Boolean calculateQualitativeIsOK(ParameterBound bound, String inspectionValue) {
        String expected = bound.getQualitativeValue();
        String actual = inspectionValue.trim();

        if (expected == null) {
            return false;
        }

        // 情况1：检验值为 "OK" 表示通过
        if ("OK".equalsIgnoreCase(actual)) {
            return true;
        }

        // 情况2：检验值包含预期值或预期值包含检验值
        if (actual.contains(expected) || expected.contains(actual)) {
            return true;
        }

        // 情况3：完全匹配
        return actual.equalsIgnoreCase(expected);
    }

    /**
     * 批量验证并返回所有错误记录
     */
    public List<QualityInspection> findInvalidIsOKRecords(List<QualityInspection> inspections) {
        List<QualityInspection> invalidRecords = new ArrayList<>();

        for (QualityInspection inspection : inspections) {
            ValidationResult result = validateIsOK(inspection);
            if (!result.isValid()) {
                log.warn("发现IsOK错误记录: batchNo={}, checkItem={}, errors={}",
                        inspection.getBatchNo(), inspection.getCheckItem(), result.getErrors());
                invalidRecords.add(inspection);
            }
        }

        return invalidRecords;
    }

    @lombok.Data
    @lombok.Builder
    public static class ValidationResult {
        private boolean valid;
        private List<String> errors;

        public static ValidationResult success() {
            return ValidationResult.builder()
                    .valid(true)
                    .errors(new ArrayList<>())
                    .build();
        }

        public static ValidationResult fail(List<String> errors) {
            return ValidationResult.builder()
                    .valid(false)
                    .errors(errors)
                    .build();
        }
    }
}