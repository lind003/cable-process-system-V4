package com.cableprocesssystem.service.validation;

import com.cableprocesssystem.domain.dto.ExcelRowData;
import com.cableprocesssystem.domain.vo.ValidationResult;
import com.cableprocesssystem.service.validation.ValidationRule;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class ValidationContext {

    @Autowired
    private final List<ValidationRule> rules;

    // 使用构造器注入，Spring会自动注入所有 ValidationRule 的实现类
    public ValidationContext(List<ValidationRule> rules) {
        this.rules = rules.stream()
                .sorted(Comparator.comparingInt(ValidationRule::getPriority))
                .collect(Collectors.toList());
        log.info("加载了 {} 个验证规则", this.rules.size());
    }

    public ValidationResult validate(ExcelRowData rowData) {
        for (ValidationRule rule : rules) {
            ValidationResult result = rule.validate(rowData);
            if (!result.isValid()) {
                log.debug("验证失败: {} - {}", rule.getRuleName(), result.getErrorJson());
                return result;
            }
        }
        return ValidationResult.success();
    }
}