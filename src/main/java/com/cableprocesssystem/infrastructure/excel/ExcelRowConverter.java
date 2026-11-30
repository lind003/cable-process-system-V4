package com.cableprocesssystem.infrastructure.excel;

import com.cableprocesssystem.domain.dto.ExcelRowData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Component
public class ExcelRowConverter {

    // 标准表头名称映射（中文 -> 字段名）- 保持作业1的配置
    private static final Map<String, String> HEADER_TO_FIELD = new HashMap<>();

    static {
        HEADER_TO_FIELD.put("批号", "batchNo");
        HEADER_TO_FIELD.put("数量", "quantity");
        HEADER_TO_FIELD.put("芯数", "fiberCount");
        HEADER_TO_FIELD.put("是否复绕", "isRewind");
        HEADER_TO_FIELD.put("物料品名", "materialId");
        HEADER_TO_FIELD.put("物料描述", "materialName");  // 关键：物料描述作为物料名称
        HEADER_TO_FIELD.put("型号", "specModel");
        HEADER_TO_FIELD.put("设备名称", "deviceName");
        HEADER_TO_FIELD.put("工序", "processType");
        HEADER_TO_FIELD.put("生产方式", "produceMode");
        HEADER_TO_FIELD.put("创建日期", "createDate");    // 实验二新增
        HEADER_TO_FIELD.put("备注信息", "remark");         // 实验二新增
        HEADER_TO_FIELD.put("项目编号", "projectCode");
        HEADER_TO_FIELD.put("项目名称", "projectName");
        HEADER_TO_FIELD.put("项目记录结果", "projectResult");
        // 可选字段
        HEADER_TO_FIELD.put("人员", "personnel");
        HEADER_TO_FIELD.put("理论加工时间", "theoreticalTime");
        HEADER_TO_FIELD.put("实际加工时间", "actualTime");
    }

    private Map<String, Integer> columnMapping = new HashMap<>();
    private boolean headersProcessed = false;

    public void setHeaderMapping(Map<Integer, String> headerRow) {
        columnMapping.clear();

        for (Map.Entry<Integer, String> entry : headerRow.entrySet()) {
            Integer index = entry.getKey();
            String headerValue = entry.getValue();

            if (headerValue != null && !headerValue.trim().isEmpty()) {
                String original = headerValue.trim();

                for (Map.Entry<String, String> mapping : HEADER_TO_FIELD.entrySet()) {
                    if (original.equals(mapping.getKey())) {
                        columnMapping.put(mapping.getValue(), index);
                        log.debug("映射: {} -> 列{}", mapping.getValue(), index);
                        break;
                    }
                }
            }
        }

        headersProcessed = true;
        log.info("列映射完成，共 {} 列: {}", columnMapping.size(), columnMapping.keySet());
    }

    public ExcelRowData convertRow(Map<Integer, String> rowData) {
        if (!headersProcessed) {
            log.warn("尚未建立列映射");
            return null;
        }

        String batchNo = getStringValue(rowData, "batchNo");
        if (batchNo == null || batchNo.isEmpty()) {
            return null;
        }

        try {
            ExcelRowData dto = new ExcelRowData();

            dto.setBatchNo(batchNo);
            dto.setQuantity(getDoubleValue(rowData, "quantity"));
            dto.setFiberCount(getIntValue(rowData, "fiberCount"));
            dto.setIsRewind(getBooleanValue(rowData, "isRewind"));
            dto.setMaterialId(getStringValue(rowData, "materialId"));
            dto.setMaterialName(getStringValue(rowData, "materialName"));  // 从物料描述来
            dto.setSpecModel(getStringValue(rowData, "specModel"));
            dto.setDeviceName(getStringValue(rowData, "deviceName"));
            dto.setProcessType(getStringValue(rowData, "processType"));

            String produceMode = getStringValue(rowData, "produceMode");
            dto.setProduceMode(produceMode != null ? produceMode : "正常生产");

            // 实验二新增
            dto.setCreateDate(getStringValue(rowData, "createDate"));
            dto.setRemark(getStringValue(rowData, "remark"));

            // 兼容作业1的日期字段
            String createDate = dto.getCreateDate();
            dto.setProduceDate(createDate);  // 用创建日期作为生产日期

            dto.setProjectCode(getStringValue(rowData, "projectCode"));
            dto.setProjectName(getStringValue(rowData, "projectName"));
            dto.setProjectResult(getStringValue(rowData, "projectResult"));

            String projectCode = dto.getProjectCode();
            if ("251".equals(projectCode)) {
                dto.setShift(dto.getProjectResult());
            }

            return dto;
        } catch (Exception e) {
            log.error("行转换失败: {}", e.getMessage());
            return null;
        }
    }

    private String getStringValue(Map<Integer, String> rowData, String fieldName) {
        Integer index = columnMapping.get(fieldName);
        if (index == null) {
            return null;
        }
        String value = rowData.get(index);
        return value != null ? value.trim() : null;
    }

    private Double getDoubleValue(Map<Integer, String> rowData, String fieldName) {
        String value = getStringValue(rowData, fieldName);
        if (value == null || value.isEmpty()) {
            return 0.0;
        }
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    private Integer getIntValue(Map<Integer, String> rowData, String fieldName) {
        String value = getStringValue(rowData, fieldName);
        if (value == null || value.isEmpty()) {
            return 0;
        }
        try {
            return Integer.parseInt(value.replaceAll("\\D", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private Boolean getBooleanValue(Map<Integer, String> rowData, String fieldName) {
        String value = getStringValue(rowData, fieldName);
        if (value == null) {
            return false;
        }
        return "TRUE".equalsIgnoreCase(value) || "true".equalsIgnoreCase(value) || "1".equals(value);
    }

    public void reset() {
        headersProcessed = false;
        columnMapping.clear();
    }
}