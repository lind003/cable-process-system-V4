package com.cableprocesssystem.service.facade;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cableprocesssystem.config.ProcessParameterConfig;
import com.cableprocesssystem.domain.dto.ExcelRowData;
import com.cableprocesssystem.domain.dto.ProcessReport;
import com.cableprocesssystem.domain.entity.*;
import com.cableprocesssystem.domain.vo.ValidationResult;
import com.cableprocesssystem.infrastructure.excel.ExcelDataListener;
import com.cableprocesssystem.infrastructure.excel.ExcelRowConverter;
import com.cableprocesssystem.utils.DateUtils;
import com.cableprocesssystem.utils.NumberUtils;
import com.cableprocesssystem.utils.StringUtils;
import com.cableprocesssystem.repository.*;
import com.cableprocesssystem.service.extraction.OperatorExtractor;
import com.cableprocesssystem.service.validation.ValidationContext;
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

@Slf4j
@Service
@RequiredArgsConstructor
public class DataProcessingFacadeV2 {

    private final ProcessParameterConfig paramConfig;
    private final MaterialRepository materialRepository;
    private final BatchRecordRepository batchRecordRepository;
    private final ProcessParameterRepository processParameterRepository;
    private final InvalidRecordRepository invalidRecordRepository;
    private final ExcelRowConverter excelRowConverter;
    private final OperatorExtractor operatorExtractor;
    private final ValidationContext validationContext;

    /**
    处理新格式Excel
     */
    @Transactional(rollbackFor = Exception.class)
    public ProcessReport processExcelV2(InputStream inputStream, String fileName) {
        long startTime = System.currentTimeMillis();

        List<String> errorMessages = new ArrayList<>();
        int validCount = 0;
        int invalidCount = 0;

        try {
            // 1. 解析并聚合Excel数据
            List<AggregatedBatchData> batchDataList = parseAndAggregate(inputStream);
            log.info("解析完成，共 {} 个批次", batchDataList.size());

            // 2. 处理每个批次
            for (AggregatedBatchData batchData : batchDataList) {
                try {
                    // 提取操机手
                    //String operator = operatorExtractor.extract(batchData.getRemark());
                    //batchData.setOperator(operator);

                    // 转换为ExcelRowData进行验证
                    ExcelRowData rowData = batchData.toExcelRowData();
                    ValidationResult validation = validationContext.validate(rowData);

                    if (!validation.isValid()) {
                        // 保存到无效记录表
                        saveInvalidRecord(batchData, validation.getErrorJson(), fileName);
                        invalidCount++;
                        log.warn("批次[{}]验证失败: {}", batchData.getBatchNo(), validation.getErrorJson());
                        continue;
                    }

                    // 保存有效数据
                    saveValidData(batchData);
                    validCount++;

                } catch (Exception e) {
                    log.error("处理批次[{}]失败: {}", batchData.getBatchNo(), e.getMessage());
                    errorMessages.add(String.format("批次[%s]: %s", batchData.getBatchNo(), e.getMessage()));
                }
            }

        } catch (Exception e) {
            log.error("文件处理失败: {}", e.getMessage(), e);
            errorMessages.add("文件解析失败: " + e.getMessage());
        }

        long processingTime = System.currentTimeMillis() - startTime;

        return ProcessReport.builder()
                .totalRows(validCount + invalidCount)
                .successBatches(validCount)
                .failBatches(invalidCount)
                .errorMessages(errorMessages)
                .processingTimeMs(processingTime)
                .build();
    }

    /**
     * 解析并聚合Excel数据
     */
    private List<AggregatedBatchData> parseAndAggregate(InputStream inputStream) {
        ExcelDataListener  listener = new ExcelDataListener(excelRowConverter);

        EasyExcel.read(inputStream)
                .sheet()
                .headRowNumber(0)//不跳过任何行，让监听器处理表头
                .registerReadListener(listener)
                .doRead();

        List<AggregatedBatchData> result = new ArrayList<>();
        for (Map<String, Object> batchMap : listener.getBatchDataList()) {
            //AggregatedBatchData data = new AggregatedBatchData();

            AggregatedBatchData data = AggregatedBatchData.fromMap(batchMap);

            // 提取操机手
            String remark = data.getRemark();
            if (remark != null && !remark.isEmpty()) {
                String operator = operatorExtractor.extract(remark);
                data.setOperator(operator);
                log.info("批次[{}] 提取操机手: {}", data.getBatchNo(), operator);
            }

            // 手动设置字段（避免类型转换问题）
            data.setBatchNo((String) batchMap.get("batchNo"));
            data.setMaterialId((String) batchMap.get("materialId"));
            data.setMaterialName((String) batchMap.get("materialName"));
            data.setSpecModel((String) batchMap.get("specModel"));
            data.setDeviceName((String) batchMap.get("deviceName"));
            data.setProcessType((String) batchMap.get("processType"));
            data.setProduceMode((String) batchMap.get("produceMode"));
            data.setCreateDate((String) batchMap.get("createDate"));
            data.setShift((String) batchMap.get("shift"));
            data.setRemark((String) batchMap.get("remark"));

            // 数值类型处理
            Object quantityObj = batchMap.get("quantity");
            data.setQuantity(quantityObj instanceof Number ? ((Number) quantityObj).doubleValue() : 0.0);

            Object fiberCountObj = batchMap.get("fiberCount");
            data.setFiberCount(fiberCountObj instanceof Number ? ((Number) fiberCountObj).intValue() : 0);

            Object isRewindObj = batchMap.get("isRewind");
            data.setRewind(isRewindObj instanceof Boolean && (Boolean) isRewindObj);

            // 获取参数Map
            @SuppressWarnings("unchecked")
            Map<String, String> paramsMap = (Map<String, String>) batchMap.get("params");
            if (paramsMap != null) {
                data.setParams(paramsMap);
            }

            result.add(data);
        }
        return result;
    }

    /**
     * 保存无效记录
     */
    private void saveInvalidRecord(AggregatedBatchData data, String reason, String fileName) {
        InvalidRecord record = new InvalidRecord();
        record.setBatchNo(data.getBatchNo());
        record.setMaterialId(data.getMaterialId());
        record.setCreateDate(data.getCreateDate());
        record.setDeviceName(data.getDeviceName());
        record.setOperator(data.getOperator());
        record.setRemark(data.getRemark());
        record.setSourceFileName(fileName);
        record.setProcessTime(LocalDateTime.now());

        // 保存8个参数的原始值
        record.setCableDiameter(data.getParamValue("254"));
        record.setSheathDiameter(data.getParamValue("256"));
        record.setInnerDie(data.getParamValue("262"));
        record.setOuterDie(data.getParamValue("263"));
        record.setScrewSpeed(data.getParamValue("265"));
        record.setScrewCurrent(data.getParamValue("267"));
        record.setProduceSpeed(data.getParamValue("257"));
        record.setActualSpeed(data.getParamValue("258"));

        record.setInvalidReason(reason);
        invalidRecordRepository.insert(record);
    }

    /**
     * 保存有效数据
     */
    private void saveValidData(AggregatedBatchData data) {
        // 1. 保存或获取物料
        Material material = saveOrGetMaterial(data);

        // 2. 检查批次是否已存在
        BatchRecord existingBatch = batchRecordRepository.findByBatchNo(data.getBatchNo());

        Long batchId;
        if (existingBatch != null) {
            // 存在则更新
            log.info("批次[{}]已存在，执行更新操作", data.getBatchNo());
            updateBatchRecord(existingBatch, data);
            batchId = existingBatch.getBatchId();

        } else {
            // 不存在则新增
            log.info("批次[{}]不存在，执行新增操作", data.getBatchNo());
            BatchRecord newRecord = createBatchRecord(data, material.getMaterialId());
            batchId = newRecord.getBatchId();
        }


        // 3. 保存工艺参数（使用统一配置）
        saveProcessParameters(data, batchId);

        log.info("批次[{}]处理完成，操机手: {}", data.getBatchNo(), data.getOperator());
    }

    /**
     * 更新已存在的批次记录
     */
    private void updateBatchRecord(BatchRecord existing, AggregatedBatchData data) {
        existing.setDeviceName(data.getDeviceName());
        existing.setProcessType(data.getProcessType());
        existing.setProduceMode(data.getProduceMode());
        existing.setProduceDate(parseExcelDate(data.getCreateDate()));
        existing.setShift(data.getShift());
        existing.setQuantity(BigDecimal.valueOf(data.getQuantity()));
        existing.setFiberCount(data.getFiberCount());
        existing.setIsRewind(data.getIsRewind());
        existing.setOperator(data.getOperator());
        existing.setRemark(data.getRemark());
        // 注意：不更新 batch_no 和 material_id（这些不应该改变）

        batchRecordRepository.updateById(existing);
        log.info("批次[{}]已更新", data.getBatchNo());
    }

    /**
     * 创建新的批次记录
     */
    private BatchRecord createBatchRecord(AggregatedBatchData data, String materialId) {
        BatchRecord record = new BatchRecord();
        record.setBatchNo(data.getBatchNo());
        record.setMaterialId(materialId);
        record.setDeviceName(data.getDeviceName());
        record.setProcessType(data.getProcessType());
        record.setProduceMode(data.getProduceMode());
        record.setProduceDate(parseExcelDate(data.getCreateDate()));
        record.setShift(data.getShift());
        record.setQuantity(BigDecimal.valueOf(data.getQuantity()));
        record.setFiberCount(data.getFiberCount());
        record.setIsRewind(data.getIsRewind());
        record.setOperator(data.getOperator());
        record.setRemark(data.getRemark());

        batchRecordRepository.insert(record);
        log.info("批次[{}]已创建", data.getBatchNo());
        return record;
    }

    /**
     * 保存或获取物料信息
     */
    private Material saveOrGetMaterial(AggregatedBatchData data) {
        Material existing = materialRepository.selectById(data.getMaterialId());
        if (existing != null) {
            return existing;
        }

        Material material = new Material();
        material.setMaterialId(data.getMaterialId());
        material.setMaterialName(data.getMaterialName());
        material.setSpecModel(data.getSpecModel());
        material.setFiberCount(data.getFiberCount());
        material.setUnit("km");

        materialRepository.insert(material);
        return material;
    }
    /**
     * 保存批次记录
     */
    private BatchRecord saveBatchRecord(AggregatedBatchData data, String materialId) {
        BatchRecord record = new BatchRecord();
        record.setBatchNo(data.getBatchNo());
        record.setMaterialId(materialId);
        record.setDeviceName(data.getDeviceName());
        record.setProcessType(data.getProcessType());
        record.setProduceMode(data.getProduceMode());
        record.setProduceDate(parseExcelDate(data.getCreateDate()));
        record.setShift(data.getShift());
        record.setQuantity(BigDecimal.valueOf(data.getQuantity()));
        record.setFiberCount(data.getFiberCount());
        record.setIsRewind(data.getIsRewind());
        record.setOperator(data.getOperator());
        record.setRemark(data.getRemark());

        batchRecordRepository.insert(record);
        return record;
    }

    /**
     * 保存工艺参数（使用统一配置）
     */
    private void saveProcessParameters(AggregatedBatchData data, Long batchId) {
        // 物理删除
        int deletedCount = processParameterRepository.physicalDeleteByBatchId(batchId);
        if (deletedCount > 0) {
            log.info("批次[{}]物理删除了 {} 条旧工艺参数", data.getBatchNo(), deletedCount);
        }

        //再插入新参数
        for (String code : paramConfig.getRequiredCodes()) {
            String rawValue = data.getParamValue(code);
            if (rawValue == null || rawValue.trim().isEmpty()) {
                log.debug("批次[{}]参数[{}]值为空，跳过", data.getBatchNo(), code);
                continue;
            }
            String paramName = paramConfig.getParamName(code);
            String unit = paramConfig.getUnit(code);

            ProcessParameter param = new ProcessParameter();
            param.setBatchId(batchId);
            param.setParamCode(code);
            param.setParamName(paramName);
            param.setUnit(unit);
            param.setRawValue(rawValue);
            param.setDeleted(0);

            // 解析数值并校验
            BigDecimal numericValue = parseNumeric(rawValue);
            param.setParamValue(numericValue);
            param.setIsValid(numericValue != null && paramConfig.isValidValue(code, numericValue));

            processParameterRepository.insert(param);
        }
        log.info("批次[{}]保存了 {} 个工艺参数", data.getBatchNo(), paramConfig.getRequiredCodes().size());
    }

    private BigDecimal parseNumeric(String value) {
        return NumberUtils.parseBigDecimal(value);
    }

    private LocalDateTime parseExcelDate(String excelDate) {
        return DateUtils.parseExcelDate(excelDate);
    }

    // 内部类

    @lombok.Data
    public static class AggregatedBatchData {
        private String batchNo;
        private String materialId;
        private String materialName;
        private String specModel;
        private String deviceName;
        private String processType;
        private String produceMode;
        private String createDate;
        private String shift;
        private double quantity;
        private int fiberCount;
        private boolean rewind;
        private String remark;
        private String operator;

        private Map<String, String> params = new HashMap<>();

        public String getParamValue(String code) {
            return params.get(code);
        }

        public void setParamValue(String code, String value) {
            params.put(code, value);
        }
        public boolean getIsRewind() {
            return rewind;
        }

        public void setIsRewind(boolean rewind) {
            this.rewind = rewind;
        }

        public ExcelRowData toExcelRowData() {
            ExcelRowData dto = new ExcelRowData();
            dto.setBatchNo(batchNo);
            dto.setMaterialId(materialId);
            dto.setCreateDate(createDate);
            dto.setDeviceName(deviceName);
            dto.setRemark(remark);
            dto.setOperator(operator);

            dto.setCableDiameter(params.get("254"));
            dto.setSheathDiameter(params.get("256"));
            dto.setInnerDie(params.get("262"));
            dto.setOuterDie(params.get("263"));
            dto.setScrewSpeed(params.get("265"));
            dto.setScrewCurrent(params.get("267"));
            dto.setProduceSpeed(params.get("257"));
            dto.setActualSpeed(params.get("258"));

            return dto;
        }

        public static AggregatedBatchData fromMap(Map<String, Object> map) {
            AggregatedBatchData data = new AggregatedBatchData();
            data.setBatchNo((String) map.get("batchNo"));
            data.setMaterialId((String) map.get("materialId"));
            data.setMaterialName((String) map.get("materialName"));
            data.setSpecModel((String) map.get("specModel"));
            data.setDeviceName((String) map.get("deviceName"));
            data.setProcessType((String) map.get("processType"));
            data.setProduceMode((String) map.get("produceMode"));
            data.setCreateDate((String) map.get("createDate"));
            data.setShift((String) map.get("shift"));
            data.setQuantity((Double) map.getOrDefault("quantity", 0.0));
            data.setFiberCount((Integer) map.getOrDefault("fiberCount", 0));

            Boolean isRewindValue = (Boolean) map.getOrDefault("isRewind", false);
            data.setIsRewind(isRewindValue);

            data.setRemark((String) map.get("remark"));

            @SuppressWarnings("unchecked")
            Map<String, String> paramsMap = (Map<String, String>) map.get("params");
            if (paramsMap != null) {
                data.setParams(paramsMap);
            }

            return data;
        }
    }
}