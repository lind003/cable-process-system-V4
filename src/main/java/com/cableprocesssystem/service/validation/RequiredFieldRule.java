package com.cableprocesssystem.service.validation;

import com.cableprocesssystem.domain.dto.ExcelRowData;
import com.cableprocesssystem.domain.vo.ValidationResult;
import org.springframework.stereotype.Component;
import com.cableprocesssystem.utils.StringUtils;
import java.util.ArrayList;
import java.util.List;

@Component
public class RequiredFieldRule implements ValidationRule {

    @Override
    public ValidationResult validate(ExcelRowData rowData) {
        List<String> missingFields = new ArrayList<>();

        // 验证10个必需字段
        if (StringUtils.isNullOrEmpty(rowData.getMaterialId())) missingFields.add("物料品号");
        if (StringUtils.isNullOrEmpty(rowData.getCreateDate())) missingFields.add("创建日期");
        if (StringUtils.isNullOrEmpty(rowData.getDeviceName())) missingFields.add("设备名称");

        // 8个工艺参数
        if (StringUtils.isNullOrEmpty(rowData.getCableDiameter())) missingFields.add("缆芯外径");
        if (StringUtils.isNullOrEmpty(rowData.getSheathDiameter())) missingFields.add("护套外径");
        if (StringUtils.isNullOrEmpty(rowData.getInnerDie())) missingFields.add("挤出内模");
        if (StringUtils.isNullOrEmpty(rowData.getOuterDie())) missingFields.add("挤出外模");
        if (StringUtils.isNullOrEmpty(rowData.getScrewSpeed())) missingFields.add("螺杆速度");
        if (StringUtils.isNullOrEmpty(rowData.getScrewCurrent())) missingFields.add("螺杆电流");
        if (StringUtils.isNullOrEmpty(rowData.getProduceSpeed())) missingFields.add("生产速度");
        if (StringUtils.isNullOrEmpty(rowData.getActualSpeed())) missingFields.add("实际生产速度");

        if (!missingFields.isEmpty()) {
            return ValidationResult.fail(
                    List.of("缺少必需字段: " + String.join(", ", missingFields))
            );
        }

        return ValidationResult.success();
    }


    @Override
    public String getRuleName() {
        return "REQUIRED_FIELD_CHECK";
    }

    @Override
    public int getPriority() {
        return 1; // 最高优先级
    }
}