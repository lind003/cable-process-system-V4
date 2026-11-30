package com.cableprocesssystem.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("quality_inspections")
public class QualityInspection {
    @TableId(type = IdType.AUTO)
    private Long inspectionId;

    private String batchNo;           // 批号（关联生产记录）
    private String workOrderNo;      // 工单号
    private String materialId;         // 物料品名
    private String materialDesc;       // 物料描述
    private String specModel;          // 物料规格

    private LocalDate produceDate;    // 生产日期
    private String checkItem;          // 检查项目
    private String standardParam;      // 标准参数
    private String checkParam;         // 检验参数描述

    private String deviceName;         // 设备名称
    private Boolean isOk;              // 是否合格
    private String inspectionValue;    // 检验值（可能是数字或"OK"）
    private String orderNo;            // 生产订单编号

    // 实验三新增字段
    private BigDecimal lowerBound;     // 定量参数下界
    private BigDecimal upperBound;     // 定量参数上界
    private String qualitativeValue;  // 定性参数值
    private Boolean isQuantitative;   // 是否定量参数 (true=定量, false=定性)
    private Boolean isOkCalculated;   // 计算出的正确IsOK值
    private String validationError;   // 验证错误信息（如果有）

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}