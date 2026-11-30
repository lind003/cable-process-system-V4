package com.cableprocesssystem.config;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

//工艺参数映射配置
@Data
@Component
@ConfigurationProperties(prefix = "cable")
public class ParamMappingConfig {

    private Map<String, ParamDefinition> paramMapping = new HashMap<>();

    @PostConstruct
    public void init() {
        // 如果配置没有加载成功，使用默认配置
        if (paramMapping == null || paramMapping.isEmpty()) {
            System.out.println("配置未加载，使用默认配置");
            addDefaultMapping("254", "缆芯外径", "mm", 0.1, 50.0);
            addDefaultMapping("256", "护套外径", "mm", 0.1, 100.0);
            addDefaultMapping("262", "挤出内模", "mm", 0.1, 50.0);
            addDefaultMapping("263", "挤出外模", "mm", 0.1, 100.0);
            addDefaultMapping("265", "螺杆速度", "rpm", 0.0, 200.0);
            addDefaultMapping("267", "螺杆电流", "A", 0.0, 500.0);
            addDefaultMapping("257", "生产速度", "m/min", 0.0, 500.0);
            addDefaultMapping("258", "实际生产速度", "m/min", 0.0, 500.0);
        }

        // 验证配置完整性
        String[] requiredCodes = {"254", "256", "262", "263", "265", "267", "257", "258"};
        for (String code : requiredCodes) {
            if (!paramMapping.containsKey(code)) {
                throw new IllegalStateException("缺少参数配置: " + code);
            }
        }
        System.out.println("参数映射配置加载成功，共 " + paramMapping.size() + " 个参数");
    }
    private void addDefaultMapping(String code, String name, String unit, double min, double max) {
        ParamDefinition def = new ParamDefinition();
        def.setName(name);
        def.setUnit(unit);
        def.setMinValue(min);
        def.setMaxValue(max);
        paramMapping.put(code, def);
    }

    public ParamDefinition getDefinition(String code) {
        return paramMapping.get(code);
    }

    @Data
    public static class ParamDefinition {
        private String name;
        private String unit;
        private double minValue;
        private double maxValue;
    }
}