// UniversalInspectionParser.java
package com.cableprocesssystem.service.extraction;

import com.cableprocesssystem.domain.vo.ParameterBound;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 通用检验参数解析器
 * 支持格式：
 * 1. a≤V≤b 或 a≤V≤bmm
 * 2. V≥a 或 V>=a
 * 3. V≤b 或 V<=b
 * 4. V=xxx（定性）
 */
@Slf4j
@Component
public class UniversalInspectionParser implements InspectionParameterParser {

    // 模式1: a≤V≤b 或 a≤V≤bmm (双边界，可能带单位)
    private static final Pattern DOUBLE_BOUND =
            Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*[≤≤]\\s*V\\s*[≤≤]\\s*(\\d+(?:\\.\\d+)?)(?:\\s*mm)?");

    // 模式2: V≥a 或 V>=a 或 a≤V (单边界下限)
    private static final Pattern LOWER_BOUND =
            Pattern.compile("V\\s*[≥≥>=]\\s*(\\d+(?:\\.\\d+)?)");

    // 模式3: V≤b 或 V<=b (单边界上限)
    private static final Pattern UPPER_BOUND =
            Pattern.compile("V\\s*[≤≤<=]\\s*(\\d+(?:\\.\\d+)?)");

    // 模式4: a≤V (另一种写法，如 "0.200≤V")
    private static final Pattern LOWER_BOUND_REVERSE =
            Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*[≤≤]\\s*V");

    // 模式5: 定性参数 V=xxx
    private static final Pattern QUALITATIVE =
            Pattern.compile("V\\s*=\\s*(.+)");

    @Override
    public boolean canParse(String paramValue) {
        if (paramValue == null || paramValue.trim().isEmpty()) {
            return false;
        }
        // 只要匹配任一模式即可
        return DOUBLE_BOUND.matcher(paramValue).find()
                || LOWER_BOUND.matcher(paramValue).find()
                || UPPER_BOUND.matcher(paramValue).find()
                || LOWER_BOUND_REVERSE.matcher(paramValue).find()
                || QUALITATIVE.matcher(paramValue).find();
    }

    @Override
    public ParameterBound parse(String paramValue) {
        if (paramValue == null || paramValue.trim().isEmpty()) {
            return null;
        }

        String trimmed = paramValue.trim();

        // 1. 尝试双边界匹配
        Matcher doubleMatcher = DOUBLE_BOUND.matcher(trimmed);
        if (doubleMatcher.find()) {
            BigDecimal lower = new BigDecimal(doubleMatcher.group(1));
            BigDecimal upper = new BigDecimal(doubleMatcher.group(2));
            log.debug("解析双边界: {} ≤ V ≤ {}", lower, upper);
            return ParameterBound.builder()
                    .isQuantitative(true)
                    .lowerBound(lower)
                    .upperBound(upper)
                    .rawExpression(trimmed)
                    .build();
        }

        // 2. 尝试单边界下限 V≥a
        Matcher lowerMatcher = LOWER_BOUND.matcher(trimmed);
        if (lowerMatcher.find()) {
            BigDecimal lower = new BigDecimal(lowerMatcher.group(1));
            log.debug("解析下边界: V ≥ {}", lower);
            return ParameterBound.builder()
                    .isQuantitative(true)
                    .lowerBound(lower)
                    .upperBound(null)
                    .rawExpression(trimmed)
                    .build();
        }

        // 3. 尝试单边界上限 V≤b
        Matcher upperMatcher = UPPER_BOUND.matcher(trimmed);
        if (upperMatcher.find()) {
            BigDecimal upper = new BigDecimal(upperMatcher.group(1));
            log.debug("解析上边界: V ≤ {}", upper);
            return ParameterBound.builder()
                    .isQuantitative(true)
                    .lowerBound(null)
                    .upperBound(upper)
                    .rawExpression(trimmed)
                    .build();
        }

        // 4. 尝试反向单边界 a≤V
        Matcher reverseMatcher = LOWER_BOUND_REVERSE.matcher(trimmed);
        if (reverseMatcher.find()) {
            BigDecimal lower = new BigDecimal(reverseMatcher.group(1));
            log.debug("解析下边界(反向): {} ≤ V", lower);
            return ParameterBound.builder()
                    .isQuantitative(true)
                    .lowerBound(lower)
                    .upperBound(null)
                    .rawExpression(trimmed)
                    .build();
        }

        // 5. 定性参数 V=xxx
        Matcher qualMatcher = QUALITATIVE.matcher(trimmed);
        if (qualMatcher.find()) {
            String qualValue = qualMatcher.group(1).trim();
            log.debug("解析定性参数: {}", qualValue);
            return ParameterBound.builder()
                    .isQuantitative(false)
                    .qualitativeValue(qualValue)
                    .rawExpression(trimmed)
                    .build();
        }

        // 无法解析，作为普通定性文本处理
        log.warn("无法解析的参数格式: {}", trimmed);
        return ParameterBound.builder()
                .isQuantitative(false)
                .qualitativeValue(trimmed)
                .rawExpression(trimmed)
                .build();
    }
}