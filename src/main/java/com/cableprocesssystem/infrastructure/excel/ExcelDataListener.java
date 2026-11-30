package com.cableprocesssystem.infrastructure.excel;

import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.event.AnalysisEventListener;
import com.cableprocesssystem.domain.dto.ExcelRowData;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
public class ExcelDataListener extends AnalysisEventListener<Map<Integer, String>> {

    @Getter
    private final List<Map<String, Object>> batchDataList = new ArrayList<>();

    private final ExcelRowConverter converter;

    private final Map<String, List<ExcelRowData>> batchGroupMap = new HashMap<>();

    private boolean isFirstRow = true;  // 关键：保持作业1的简单标记

    public ExcelDataListener(ExcelRowConverter converter) {
        this.converter = converter;
    }

    @Override
    public void invoke(Map<Integer, String> rowData, AnalysisContext context) {
        try {
            // 第一行是表头，用于建立列映射（作业1的正确逻辑）
            if (isFirstRow) {
                converter.setHeaderMapping(rowData);
                isFirstRow = false;
                return;
            }

            ExcelRowData converted = converter.convertRow(rowData);
            if (converted != null && converted.getBatchNo() != null && !converted.getBatchNo().isEmpty()) {
                batchGroupMap.computeIfAbsent(converted.getBatchNo(), k -> new ArrayList<>())
                        .add(converted);
            }
        } catch (Exception e) {
            log.warn("行转换失败: {}", e.getMessage());
        }
    }

    @Override
    public void doAfterAllAnalysed(AnalysisContext context) {
        int totalRows = batchGroupMap.values().stream().mapToInt(List::size).sum();
        log.info("Excel解析完成，共 {} 行，{} 个批次", totalRows, batchGroupMap.size());

        for (Map.Entry<String, List<ExcelRowData>> entry : batchGroupMap.entrySet()) {
            try {
                Map<String, Object> batchData = aggregateBatchData(entry.getValue());
                if (batchData != null && !batchData.isEmpty()) {
                    batchDataList.add(batchData);
                }
            } catch (Exception e) {
                log.error("批次[{}]聚合失败: {}", entry.getKey(), e.getMessage());
            }
        }

        log.info("批次聚合完成，共 {} 个有效批次", batchDataList.size());

        converter.reset();
        isFirstRow = true;
        batchGroupMap.clear();
    }

    private Map<String, Object> aggregateBatchData(List<ExcelRowData> rows) {
        if (rows == null || rows.isEmpty()) {
            return null;
        }

        ExcelRowData firstRow = rows.stream()
                .filter(row -> row.getBatchNo() != null)
                .findFirst()
                .orElse(null);

        if (firstRow == null) {
            return null;
        }

        Map<String, Object> batchData = new HashMap<>();

        // 基础字段
        batchData.put("batchNo", firstRow.getBatchNo());
        batchData.put("materialId", firstRow.getMaterialId());
        batchData.put("materialName", firstRow.getMaterialName());
        batchData.put("specModel", firstRow.getSpecModel());
        batchData.put("deviceName", firstRow.getDeviceName());
        batchData.put("processType", firstRow.getProcessType());
        batchData.put("produceMode", firstRow.getProduceMode());
        batchData.put("quantity", firstRow.getQuantity());
        batchData.put("fiberCount", firstRow.getFiberCount());
        batchData.put("isRewind", firstRow.getIsRewind());

        // 日期
        String produceDate = rows.stream()
                .map(ExcelRowData::getProduceDate)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
        batchData.put("produceDate", produceDate);

        // 班次
        String shift = rows.stream()
                .map(ExcelRowData::getShift)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
        batchData.put("shift", shift);

        // 实验二新增：创建日期和备注
        String createDate = rows.stream()
                .map(ExcelRowData::getCreateDate)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
        batchData.put("createDate", createDate);

        String remark = rows.stream()
                .map(ExcelRowData::getRemark)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
        batchData.put("remark", remark);

        // 收集参数
        Map<String, String> paramMap = new HashMap<>();
        for (ExcelRowData row : rows) {
            if (row.getProjectCode() != null && row.getProjectResult() != null) {
                paramMap.put(row.getProjectCode(), row.getProjectResult());
            }
        }
        batchData.put("params", paramMap);

        return batchData;
    }
}