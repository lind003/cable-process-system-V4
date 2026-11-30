package com.cableprocesssystem.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("invalid_records")
public class InvalidRecord {
    @TableId(type = IdType.AUTO)
    private Long invalidId;

    // 关键标识字段
    private String batchNo;           // 批号
    private String materialId;        // 物料品号
    private String createDate;        // 创建日期（原始字符串）
    private String deviceName;        // 设备名称
    private String operator;          // 操机手（从备注提取）
    private String remark;            // 备注信息（原始）

    // 8个工艺参数原始值（全部保存为字符串，包括空值）
    private String cableDiameter;     // 缆芯外径(254)
    private String sheathDiameter;    // 护套外径(256)
    private String innerDie;          // 挤出内模(262)
    private String outerDie;          // 挤出外模(263)
    private String screwSpeed;        // 螺杆速度(265)
    private String screwCurrent;      // 螺杆电流(267)
    private String produceSpeed;      // 生产速度(257)
    private String actualSpeed;       // 实际生产速度(258)

    //原始文件来源追溯信息
    private String sourceFileName;     // 来源文件名
    private Integer sourceRowNum;      // 原始行号
    private LocalDateTime processTime; // 处理时间

    // 无效原因（JSON格式，记录所有验证失败信息）
    private String invalidReason;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}