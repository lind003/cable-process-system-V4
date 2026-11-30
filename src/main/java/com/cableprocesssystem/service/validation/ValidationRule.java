package com.cableprocesssystem.service.validation;

import com.cableprocesssystem.domain.dto.ExcelRowData;
import com.cableprocesssystem.domain.vo.ValidationResult;

public interface ValidationRule {
    ValidationResult validate(ExcelRowData rowData);
    String getRuleName();
    int getPriority(); // 优先级，数字越小越先执行
}