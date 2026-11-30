package com.cableprocesssystem.domain.dto;

import lombok.Data;
import java.util.Map;


//Excel行数据DTO
@Data
public class ExcelRowData {
    //作业1和实验二共有字段
    private String batchNo;
    private String materialId;  //物料品名
    private String materialName;    //物料描述
    private String materialDesc;
    private String specModel;       //型号
    private String deviceName;      //设备名称
    private String processType;     //工序
    private String produceMode;     //生产方式
    private String produceDate;     //作业一日期字段
    private String shift;
    private Double quantity;
    private Integer fiberCount;
    private Boolean isRewind;
    private String projectCode;     //项目编号
    private String projectName;     //项目名称
    private String projectResult;   //项目记录结果

    //实验二新增
    private String createDate;      //Excel序列号格式日期
    private String remark;      //备注信息
    private String operator;    //操机手（从remark解析）

    //8个工艺参数字段（用于无线记录保存）
    private String cableDiameter;
    private String sheathDiameter;
    private String innerDie;
    private String outerDie;
    private String screwSpeed;
    private String screwCurrent;
    private String produceSpeed;
    private String actualSpeed;

    //获取原始日志记录
    public Map<String, Object> toMap(){
        return Map.of(
                "batchNo",batchNo,
                "materialId",materialId,
                "projectCode",projectCode,
                "projectResult",projectResult,
                "operator", operator,
                "createDate", createDate
        );
    }
}
