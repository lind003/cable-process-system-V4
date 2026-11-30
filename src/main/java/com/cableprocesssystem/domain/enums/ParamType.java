package com.cableprocesssystem.domain.enums;

import lombok.Getter;

//工艺参数类型枚举

/**
 * 工艺参数类型枚举
 * 注意：此枚举已标记为废弃，请使用 ProcessParameterConfig 替代
 */
@Getter
public enum ParamType {
    CABLE_DIAMETER("254", "缆芯外径", "mm"),
    SHEATH_DIAMETER("256", "护套外径", "mm"),
    EXTRUSION_INNER_DIE("262", "挤出内模", "mm"),
    EXTRUSION_OUTER_DIE("263", "挤出外模", "mm"),
    SCREW_SPEED("265", "螺杆速度", "rpm"),
    SCREW_CURRENT("267", "螺杆电流", "A"),
    PRODUCE_SPEED("257", "生产速度", "m/min"),
    ACTUAL_SPEED("258", "实际生产速度", "m/min");

    private final String code;
    private final String name;
    private final String unit;

    ParamType(String code, String name, String unit) {
        this.code = code;
        this.name = name;
        this.unit = unit;
    }

    public static ParamType fromCode(String code){
        for (ParamType type : ParamType.values()) {
            if (type.getCode().equals(code)){
                return type;
            }
        }
        throw new IllegalArgumentException("未知参数编码:" + code);
    }
}
