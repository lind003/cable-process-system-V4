package com.cableprocesssystem.service.validation;

import com.cableprocesssystem.domain.dto.ExcelRowData;
import com.cableprocesssystem.domain.vo.ValidationResult;
import org.springframework.stereotype.Component;
import java.util.ArrayList;
import java.util.List;

@Component
public class LogicalRelationRule implements ValidationRule {

    @Override
    public ValidationResult validate(ExcelRowData rowData) {
        List<String> violations = new ArrayList<>();

        // 规则1：缆芯外径 < 护套外径
        if (hasValue(rowData.getCableDiameter()) && hasValue(rowData.getSheathDiameter())) {
            try {
                double cable = parseDouble(rowData.getCableDiameter());
                double sheath = parseDouble(rowData.getSheathDiameter());
                if (cable >= sheath) {
                    violations.add(String.format(
                            "缆芯外径(%.2f) >= 护套外径(%.2f)，应满足缆芯外径 < 护套外径",
                            cable, sheath
                    ));
                }
            } catch (NumberFormatException e) {
                violations.add("缆芯外径或护套外径格式错误，无法比较");
            }
        }

        // 规则2：挤出内模 < 挤出外模
        if (hasValue(rowData.getInnerDie()) && hasValue(rowData.getOuterDie())) {
            try {
                double inner = parseDouble(rowData.getInnerDie());
                double outer = parseDouble(rowData.getOuterDie());
                if (inner >= outer) {
                    violations.add(String.format(
                            "挤出内模(%.2f) >= 挤出外模(%.2f)，应满足挤出内模 < 挤出外模",
                            inner, outer
                    ));
                }
            } catch (NumberFormatException e) {
                violations.add("挤出内模或挤出外模格式错误，无法比较");
            }
        }

        if (!violations.isEmpty()) {
            return ValidationResult.fail(violations);
        }

        return ValidationResult.success();
    }

    private boolean hasValue(String value) {
        return value != null && !value.trim().isEmpty() && !"/".equals(value.trim());
    }

    private double parseDouble(String value) throws NumberFormatException {
        // 处理可能的多值（如"130 145 155"），取第一个
        String firstValue = value.trim().split("\\s+")[0];
        // 处理范围值（如"10.400≤V≤11.200"），提取数字
        if (firstValue.contains("≤")) {
            // 提取范围中的具体值，这里简化处理
            return Double.parseDouble(firstValue.replaceAll("[^\\d.]", ""));
        }
        return Double.parseDouble(firstValue);
    }

    @Override
    public String getRuleName() {
        return "LOGICAL_RELATION_CHECK";
    }

    @Override
    public int getPriority() {
        return 2;
    }
}