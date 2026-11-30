package com.cableprocesssystem.service.facade;

import com.alibaba.excel.EasyExcel;
import com.cableprocesssystem.config.ParamMappingConfig;
import com.cableprocesssystem.domain.dto.ProcessReport;
import com.cableprocesssystem.domain.entity.BatchRecord;
import com.cableprocesssystem.domain.entity.Material;
import com.cableprocesssystem.domain.entity.ProcessParameter;
import com.cableprocesssystem.infrastructure.excel.ExcelDataListener;
import com.cableprocesssystem.infrastructure.excel.ExcelRowConverter;
import com.cableprocesssystem.utils.DateUtils;
import com.cableprocesssystem.repository.BatchRecordRepository;
import com.cableprocesssystem.repository.MaterialRepository;
import com.cableprocesssystem.repository.ProcessParameterRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 数据处理门面类
 * 负责协调Excel文件处理、数据验证、保存等核心业务流程
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DataProcessingFacade {

    private final MaterialRepository materialRepository;
    private final BatchRecordRepository batchRecordRepository;
    private final ProcessParameterRepository processParameterRepository;
    private final ExcelRowConverter excelRowConverter;
    private final ParamMappingConfig paramMappingConfig;

    /**
     * 处理上传的Excel文件
     *
     * @param inputStream 文件输入流
     * @param fileName    文件名
     * @return 处理报告
     */
    @Transactional(rollbackFor = Exception.class)
    public ProcessReport processExcel(InputStream inputStream, String fileName) {
        long startTime = System.currentTimeMillis();

        List<String> errorMessages = new ArrayList<>();
        int successCount = 0;
        int failCount = 0;

        try {
            // 使用自定义监听器读取Excel
            ExcelRowConverter converter = new ExcelRowConverter();
            ExcelDataListener listener = new ExcelDataListener(excelRowConverter);

            EasyExcel.read(inputStream)
                    .sheet()
                    .headRowNumber(0)// 1，让EasyExcel自动跳过表头行，0不跳过任何行自己处理表头
                    .registerReadListener(listener)
                    .doRead();

            // 获取聚合后的批次数据
            List<Map<String, Object>> batchDataList = listener.getBatchDataList();
            log.info("读取到 {} 个批次", batchDataList.size());

            // 处理每个批次
            for (Map<String, Object> batchData : batchDataList) {
                try {
                    processBatch(batchData);
                    successCount++;
                } catch (Exception e) {
                    failCount++;
                    String batchNo = (String) batchData.get("batchNo");
                    String msg = String.format("批次[%s]处理失败: %s", batchNo, e.getMessage());
                    errorMessages.add(msg);
                    log.error(msg, e);
                }
            }

        } catch (Exception e) {
            log.error("文件处理失败: {}", e.getMessage(), e);
            errorMessages.add("文件解析失败: " + e.getMessage());
        }

        long processingTime = System.currentTimeMillis() - startTime;

        return ProcessReport.builder()
                .totalRows(successCount + failCount)
                .successBatches(successCount)
                .failBatches(failCount)
                .errorMessages(errorMessages)
                .processingTimeMs(processingTime)
                .build();
    }

    /**
     * 处理单个批次数据
     *
     * @param batchData 聚合后的批次数据
     */
    private void processBatch(Map<String, Object> batchData) {
        String batchNo = (String) batchData.get("batchNo");

        // 检查批次是否已存在
        if (batchRecordRepository.existsByBatchNo(batchNo)) {
            log.warn("批次[{}]已存在，跳过", batchNo);
            return;
        }

        // 保存或获取物料信息
        Material material = saveOrGetMaterial(batchData);

        // 保存批次记录
        BatchRecord batchRecord = saveBatchRecord(batchData, material.getMaterialId());

        // 提取并保存工艺参数
        @SuppressWarnings("unchecked")
        Map<String, String> params = (Map<String, String>) batchData.get("params");
        List<ProcessParameter> parameters = extractParameters(params, batchRecord.getBatchId(), batchNo);

        // 批量保存参数
        for (ProcessParameter param : parameters) {
            processParameterRepository.insert(param);
        }

        log.info("批次[{}]处理完成，保存了 {} 个参数", batchNo, parameters.size());
    }

    /**
     * 保存或获取物料信息
     *
     * @param batchData 批次数据
     * @return 物料实体
     */
    private Material saveOrGetMaterial(Map<String, Object> batchData) {
        String materialId = (String) batchData.get("materialId");

        Material existing = materialRepository.selectById(materialId);
        if (existing != null) {
            return existing;
        }

        Material material = new Material();
        material.setMaterialId(materialId);
        material.setMaterialName((String) batchData.get("materialName"));
        material.setSpecModel((String) batchData.get("specModel"));

        Integer fiberCount = (Integer) batchData.get("fiberCount");
        material.setFiberCount(fiberCount != null ? fiberCount : 0);
        material.setUnit("km");

        materialRepository.insert(material);
        log.info("新建物料: {}", materialId);

        return material;
    }

    /**
     * 保存批次记录
     *
     * @param batchData  批次数据
     * @param materialId 物料ID
     * @return 批次记录实体
     */
    private BatchRecord saveBatchRecord(Map<String, Object> batchData, String materialId) {
        BatchRecord record = new BatchRecord();
        record.setBatchNo((String) batchData.get("batchNo"));
        record.setMaterialId(materialId);
        record.setDeviceName((String) batchData.get("deviceName"));
        record.setProcessType((String) batchData.get("processType"));
        record.setProduceMode((String) batchData.get("produceMode"));
        record.setProduceDate(parseDateTime((String) batchData.get("produceDate")));
        record.setShift((String) batchData.get("shift"));

        Double quantity = (Double) batchData.get("quantity");
        if (quantity != null) {
            record.setQuantity(BigDecimal.valueOf(quantity));
        }

        record.setFiberCount((Integer) batchData.get("fiberCount"));
        record.setIsRewind((Boolean) batchData.get("isRewind"));

        batchRecordRepository.insert(record);
        return record;
    }

    /**
     * 提取工艺参数
     *
     * @param params    参数映射（参数代码 -> 参数值）
     * @param batchId   批次ID
     * @param batchNo   批次号
     * @return 工艺参数列表
     */
    private List<ProcessParameter> extractParameters(Map<String, String> params, Long batchId, String batchNo) {
        List<ProcessParameter> parameters = new ArrayList<>();

        // 定义需要的参数代码集合（8个必需参数）
        Set<String> requiredCodes = new HashSet<>(Arrays.asList("254", "256", "262", "263", "265", "267", "257", "258"));

        for (Map.Entry<String, String> entry : params.entrySet()) {
            String paramCode = entry.getKey();

            // 只处理需要的参数
            if (!requiredCodes.contains(paramCode)) {
                continue;
            }

            String paramValue = entry.getValue();
            if (paramValue != null && !paramValue.trim().isEmpty() && !"/".equals(paramValue.trim())) {
                ProcessParameter param = new ProcessParameter();
                param.setBatchId(batchId);
                param.setParamCode(paramCode);

                // 从配置获取参数名称和单位
                ParamMappingConfig.ParamDefinition definition = paramMappingConfig.getDefinition(paramCode);
                if (definition != null) {
                    param.setParamName(definition.getName());
                    param.setUnit(definition.getUnit());
                } else {
                    param.setParamName(paramCode);
                    param.setUnit(getUnitByCode(paramCode));
                }

                param.setRawValue(paramValue);

                try {
                    double numericValue = Double.parseDouble(paramValue.trim());
                    param.setParamValue(BigDecimal.valueOf(numericValue));
                    param.setIsValid(true);

                    // 验证范围
                    if (definition != null) {
                        if (numericValue < definition.getMinValue() || numericValue > definition.getMaxValue()) {
                            log.warn("批次[{}]参数[{}]值{}超出范围[{}, {}]",
                                    batchNo, paramCode, numericValue, definition.getMinValue(), definition.getMaxValue());
                            param.setIsValid(false);
                        }
                    }
                } catch (NumberFormatException e) {
                    log.warn("批次[{}]参数[{}]值解析失败: {}, 使用默认值0", batchNo, paramCode, paramValue);
                    param.setParamValue(BigDecimal.ZERO);
                    param.setIsValid(false);
                }

                parameters.add(param);
                log.debug("批次[{}]提取参数: code={}, name={}, value={}, isValid={}",
                        batchNo, paramCode, param.getParamName(), paramValue, param.getIsValid());
            }
        }

        // 只警告，不抛出异常
        validateRequiredParameters(parameters, batchNo);
        return parameters;
    }

    /**
     * 验证必需的8个参数是否齐全
     *
     * @param parameters 已提取的参数列表
     * @param batchNo    批次号
     */
    private void validateRequiredParameters(List<ProcessParameter> parameters, String batchNo) {
        Set<String> existingCodes = parameters.stream()
                .map(ProcessParameter::getParamCode)
                .collect(Collectors.toSet());

        Set<String> requiredCodes = new HashSet<>(Arrays.asList("254", "256", "262", "263", "265", "267", "257", "258"));

        List<String> missing = requiredCodes.stream()
                .filter(code -> !existingCodes.contains(code))
                .collect(Collectors.toList());

        if (!missing.isEmpty()) {
            // 警告而不是抛出异常，让数据能入库
            log.warn("批次[{}]参数不完整，缺少: {}", batchNo, missing);
            // 不抛出异常，继续处理
        }
    }

    /**
     * 根据参数代码获取单位（备用方案）
     *
     * @param paramCode 参数代码
     * @return 单位
     */
    private String getUnitByCode(String paramCode) {
        Map<String, String> unitMap = new HashMap<>();
        unitMap.put("254", "mm");
        unitMap.put("256", "mm");
        unitMap.put("262", "mm");
        unitMap.put("263", "mm");
        unitMap.put("265", "rpm");
        unitMap.put("267", "A");
        unitMap.put("257", "m/min");
        unitMap.put("258", "m/min");
        return unitMap.getOrDefault(paramCode, "");
    }

    /**
     * 解析日期时间字符串
     */
    private LocalDateTime parseDateTime(String dateStr) {
        return DateUtils.parseDateTime(dateStr);
    }
}