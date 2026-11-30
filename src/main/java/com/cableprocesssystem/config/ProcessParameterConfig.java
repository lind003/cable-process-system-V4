package com.cableprocesssystem.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.*;

/**
 * 工艺参数统一配置
 * 对应application.yml中的cable.param配置
 */
@Data
@Component
@ConfigurationProperties(prefix = "cable.param")
public class ProcessParameterConfig {

    private List<String> requiredCodes;
    private List<String> vectorFields;
    private Map<String, ParamDefinition> details = new HashMap<>();

    @Data
    public static class ParamDefinition {
        private String name;
        private String unit;
        private double minValue;
        private double maxValue;
        private int precision;
        private String description;
        private List<String> aliases;
    }

    @Data
    public static class ParamInfo {
        private String code;
        private String name;
        private String unit;
        private double minValue;
        private double maxValue;

        public ParamInfo(String code, ParamDefinition def) {
            this.code = code;
            this.name = def.getName();
            this.unit = def.getUnit();
            this.minValue = def.getMinValue();
            this.maxValue = def.getMaxValue();
        }
    }

    @Data
    public static class Range {
        private double min;
        private double max;

        public Range(double min, double max) {
            this.min = min;
            this.max = max;
        }
    }

    /**
     * 获取参数定义
     */
    public ParamDefinition getDefinition(String code) {
        return details.get(code);
    }

    /**
     * 获取参数名称
     */
    public String getParamName(String code) {
        ParamDefinition def = details.get(code);
        return def != null ? def.getName() : code;
    }

    /**
     * 根据名称查找编码
     */
    public String findCodeByName(String name) {
        for (Map.Entry<String, ParamDefinition> entry : details.entrySet()) {
            if (entry.getValue().getName().equals(name)) {
                return entry.getKey();
            }
            if (entry.getValue().getAliases() != null) {
                for (String alias : entry.getValue().getAliases()) {
                    if (alias.equals(name)) {
                        return entry.getKey();
                    }
                }
            }
        }
        return null;
    }

    /**
     * 获取参数单位
     */
    public String getUnit(String code) {
        ParamDefinition def = details.get(code);
        return def != null ? def.getUnit() : "";
    }

    /**
     * 验证数值是否在合法范围内（double版本）
     */
    public boolean isValidValue(String code, double value) {
        ParamDefinition def = details.get(code);
        if (def == null) {
            return true; // 未定义参数默认通过
        }
        return value >= def.getMinValue() && value <= def.getMaxValue();
    }

    /**
     * 验证数值是否在合法范围内（BigDecimal版本）
     */
    public boolean isValidValue(String code, BigDecimal value) {
        if (value == null) return false;
        return isValidValue(code, value.doubleValue());
    }

    /**
     * 获取所有参数编码
     * 获取所有参数编码（List版本，最常用）
     */
    public List<String> getAllCodes() {
        return new ArrayList<>(details.keySet());
    }
    /**
     * 获取所有参数编码（Set版本）
     */
    public Set<String> getAllCodeSet() {
        return new HashSet<>(details.keySet());
    }

    /**
     * 获取必需参数编码列表（List版本）
     */
    public List<String> getRequiredCodes() {
        return requiredCodes != null ? requiredCodes : List.of();
    }

    /**
     * 获取必需参数编码（Set版本）
     */
    public Set<String> getRequiredCodeSet() {
        return requiredCodes != null ? new HashSet<>(requiredCodes) : new HashSet<>();
    }

    /**
     * 获取参数列表（返回ParamInfo列表）
     */
    public List<ParamInfo> getParamList() {
        List<ParamInfo> list = new ArrayList<>();
        for (Map.Entry<String, ParamDefinition> entry : details.entrySet()) {
            list.add(new ParamInfo(entry.getKey(), entry.getValue()));
        }
        return list;
    }

    /**
     * 获取参数的范围
     */
    public Range getRange(String code) {
        ParamDefinition def = details.get(code);
        if (def == null) {
            return null;
        }
        return new Range(def.getMinValue(), def.getMaxValue());
    }


}