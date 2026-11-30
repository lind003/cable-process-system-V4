package com.cableprocesssystem.domain.vo;

import lombok.Builder;
import lombok.Data;
import java.util.List;

@Data
@Builder
public class ValidationResult {
    private boolean valid;
    private List<String> errors;      // 所有错误信息
    private String errorJson;         // JSON格式存储

    public static ValidationResult success() {
        return ValidationResult.builder()
                .valid(true)
                .errors(List.of())
                .build();
    }

    public static ValidationResult fail(List<String> errors) {
        return ValidationResult.builder()
                .valid(false)
                .errors(errors)
                .errorJson(String.join("; ", errors))
                .build();
    }
}