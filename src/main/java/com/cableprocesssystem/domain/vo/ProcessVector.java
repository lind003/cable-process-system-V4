package com.cableprocesssystem.domain.vo;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;

@Data
@Builder
public class ProcessVector {
    private BigDecimal cableDiameter;   // 缆芯外径(254)
    private BigDecimal sheathDiameter;  // 护套外径(256)
    private BigDecimal innerDie;        // 挤出内模(262)
    private BigDecimal outerDie;        // 挤出外模(263)
    private BigDecimal screwSpeed;      // 螺杆速度(265)
    private BigDecimal screwCurrent;    // 螺杆电流(267)
    private BigDecimal actualSpeed;     // 实际生产速度(258)
    private String deviceName;          // 设备名称

    /**
     * 生成向量的唯一标识key
     * 格式：cable|sheath|inner|outer|speed|current|actual|device
     */
    public String toVectorKey() {
        return String.format("%s|%s|%s|%s|%s|%s|%s|%s",
                cableDiameter != null ? cableDiameter.toPlainString() : "NULL",
                sheathDiameter != null ? sheathDiameter.toPlainString() : "NULL",
                innerDie != null ? innerDie.toPlainString() : "NULL",
                outerDie != null ? outerDie.toPlainString() : "NULL",
                screwSpeed != null ? screwSpeed.toPlainString() : "NULL",
                screwCurrent != null ? screwCurrent.toPlainString() : "NULL",
                actualSpeed != null ? actualSpeed.toPlainString() : "NULL",
                deviceName != null ? deviceName : "NULL"
        );
    }

    /**
     * 从字符串key解析（用于反序列化）
     */
    public static ProcessVector fromVectorKey(String key) {
        String[] parts = key.split("\\|");
        if (parts.length != 8) return null;

        return ProcessVector.builder()
                .cableDiameter(parseBigDecimal(parts[0]))
                .sheathDiameter(parseBigDecimal(parts[1]))
                .innerDie(parseBigDecimal(parts[2]))
                .outerDie(parseBigDecimal(parts[3]))
                .screwSpeed(parseBigDecimal(parts[4]))
                .screwCurrent(parseBigDecimal(parts[5]))
                .actualSpeed(parseBigDecimal(parts[6]))
                .deviceName("NULL".equals(parts[7]) ? null : parts[7])
                .build();
    }

    private static BigDecimal parseBigDecimal(String s) {
        return "NULL".equals(s) ? null : new BigDecimal(s);
    }
}