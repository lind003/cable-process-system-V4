package com.cableprocesssystem.service.statistics;

import com.cableprocesssystem.config.ProcessParameterConfig;
import com.cableprocesssystem.domain.entity.CorrelationAnalysis;
import com.cableprocesssystem.domain.vo.CorrelationResult;
import com.cableprocesssystem.repository.BatchRecordRepository;
import com.cableprocesssystem.repository.CorrelationAnalysisRepository;
import com.cableprocesssystem.repository.ProcessParameterRepository;
import com.cableprocesssystem.repository.QualityInspectionRepository;
import com.cableprocesssystem.utils.PythonBridgeUtil;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

/**
 * 相关性分析服务（实验四核心）
 * 计算8x10关联分析表（Pearson相关系数）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CorrelationAnalysisService {

    private final PythonBridgeUtil pythonBridgeUtil;
    private final ProcessParameterRepository processParameterRepository;
    private final QualityInspectionRepository qualityInspectionRepository;
    private final BatchRecordRepository batchRecordRepository;
    private final CorrelationAnalysisRepository correlationAnalysisRepository;
    private final ProcessParameterConfig paramConfig;

    // 8个工艺参数编码
    private static final String[] PROCESS_PARAM_CODES = {"254", "256", "262", "263", "265", "267", "257", "258"};

    // Top10定量品质检验字段（按出现频率排序）
    private static final String[] TOP10_QUALITY_PARAMS = {
            "护套厚度1", "护套厚度4", "护套厚度2", "护套厚度6",
            "护套厚度5", "护套厚度3", "测试长度", "套管壁厚",
            "套管外径", "衰减值1310"
    };

    /**
     * 构建联合数据：按批号关联工序参数和品质检验数据
     */
    public List<Map<String, Object>> buildJointData(String materialId) {
        log.info("构建联合数据，物料品号: {}", materialId);

        // 获取所有有效的批号（工序记录中有完整8个参数的批号）
        List<Map<String, Object>> jointData = new ArrayList<>();

        try {
            // 1. 获取工序记录中的批号及其参数
            List<Map<String, Object>> processRecords = fetchProcessRecords(materialId);
            log.info("工序记录批次数: {}", processRecords.size());

            // 2. 获取品质检验数据
            List<Map<String, Object>> qualityRecords = fetchQualityRecords(materialId);
            log.info("品质检验批次数: {}", qualityRecords.size());

            // 3. 按批号关联
            Map<String, Map<String, Object>> processMap = new HashMap<>();
            for (Map<String, Object> record : processRecords) {
                String batchNo = (String) record.get("batch_no");
                if (batchNo != null) {
                    processMap.put(batchNo, record);
                }
            }


            Map<String, Map<String, Object>> qualityMap = new HashMap<>();
            for (Map<String, Object> record : qualityRecords) {
                String batchNo = (String) record.get("batch_no");
                if (batchNo != null) {
                    qualityMap.put(batchNo, record);
                }
            }

            // 4. 合并共同批号的数据
            for (String batchNo : processMap.keySet()) {
                if (qualityMap.containsKey(batchNo)) {
                    Map<String, Object> merged = new HashMap<>();
                    merged.put("batch_no", batchNo);
                    merged.putAll(processMap.get(batchNo));
                    merged.putAll(qualityMap.get(batchNo));
                    jointData.add(merged);
                }
            }

            // 限制数据量，避免Python内存溢出
            int maxJointData = 3000;
            if (jointData.size() > maxJointData) {
                log.warn("联合数据过多({}条)，截取前{}条", jointData.size(), maxJointData);
                jointData = jointData.subList(0, maxJointData);
            }

            log.info("联合数据批次数: {}", jointData.size());

        } catch (Exception e) {
            log.error("构建联合数据失败", e);
        }

        return jointData;
    }

    /**
     * 获取工序记录数据
     */
    private List<Map<String, Object>> fetchProcessRecords(String materialId) {
        List<Map<String, Object>> records = new ArrayList<>();
        try {
            // 使用MyBatis查询
            List<Map<String, Object>> rawRecords;
            if (materialId != null && !materialId.isEmpty() && !"ALL".equals(materialId)) {
                rawRecords = processParameterRepository.findProcessParamsWithBatchByMaterial(materialId);
            } else {
                rawRecords = processParameterRepository.findAllProcessParamsWithBatch();
            }

            // 按批号分组，将参数转为列
            Map<String, Map<String, Object>> batchParams = new HashMap<>();
            for (Map<String, Object> row : rawRecords) {
                String batchNo = (String) row.get("batch_no");
                String paramCode = (String) row.get("param_code");
                Object paramValue = row.get("param_value");

                if (batchNo == null || paramCode == null) continue;

                batchParams.computeIfAbsent(batchNo, k -> new HashMap<>());
                batchParams.get(batchNo).put("batch_no", batchNo);

                // 将参数编码转为名称
                String paramName = paramConfig.getParamName(paramCode);
                if (paramName != null) {
                    batchParams.get(batchNo).put(paramName, paramValue);
                }
            }

            // 只保留有完整8个参数的批次
            String[] allProcessNames = getAllProcessParamNames();
            for (Map<String, Object> record : batchParams.values()) {
                boolean hasAllParams = true;
                for (String name : allProcessNames) {
                    if (!record.containsKey(name) || record.get(name) == null) {
                        hasAllParams = false;
                        break;
                    }
                }
                if (hasAllParams) {
                    records.add(record);
                }
            }

        } catch (Exception e) {
            log.error("获取工序记录失败", e);
        }
        return records;
    }

    /**
     * 获取品质检验记录数据
     */
    private List<Map<String, Object>> fetchQualityRecords(String materialId) {
        List<Map<String, Object>> records = new ArrayList<>();
        try {
            List<Map<String, Object>> rawRecords;
            if (materialId != null && !materialId.isEmpty() && !"ALL".equals(materialId)) {
                rawRecords = qualityInspectionRepository.findQuantitativeByMaterial(materialId);
            } else {
                rawRecords = qualityInspectionRepository.findAllQuantitative();
            }

            // 按批号分组，将检查项目转为列
            Map<String, Map<String, Object>> batchQuality = new HashMap<>();
            for (Map<String, Object> row : rawRecords) {
                String batchNo = (String) row.get("batch_no");
                String checkItem = (String) row.get("check_item");
                Object inspectionValue = row.get("inspection_value");

                if (batchNo == null || checkItem == null) continue;

                batchQuality.computeIfAbsent(batchNo, k -> new HashMap<>());
                batchQuality.get(batchNo).put("batch_no", batchNo);
                batchQuality.get(batchNo).put(checkItem, inspectionValue);
            }

            records.addAll(batchQuality.values());

        } catch (Exception e) {
            log.error("获取品质检验记录失败", e);
        }
        return records;
    }

    /**
     * 计算8x10关联分析表
     */
    @Transactional
    public List<CorrelationResult> calculateCorrelationMatrix(String materialId) {
        log.info("计算关联分析矩阵，物料品号: {}", materialId);

        // 1. 构建联合数据
        List<Map<String, Object>> jointData = buildJointData(materialId);

        if (jointData.isEmpty()) {
            log.warn("联合数据为空，无法计算相关性");
            return Collections.emptyList();
        }

        // 2. 构建Python脚本参数
        Map<String, Object> params = buildPythonParams(jointData, materialId);

        // 3. 调用Python脚本计算
        JsonNode result = pythonBridgeUtil.executePythonScript("correlation_analysis.py", params);

        // 4. 解析结果
        return parseCorrelationResults(result, materialId);
    }

    /**
     * 构建Python脚本参数
     */
    private Map<String, Object> buildPythonParams(List<Map<String, Object>> jointData, String materialId) {
        // 工艺参数定义
        List<Map<String, String>> processParams = new ArrayList<>();
        for (String code : PROCESS_PARAM_CODES) {
            Map<String, String> def_ = new HashMap<>();
            def_.put("code", code);
            def_.put("name", paramConfig.getParamName(code));
            processParams.add(def_);
        }

        // 品质检验参数定义
        List<Map<String, String>> qualityParams = new ArrayList<>();
        for (String name : TOP10_QUALITY_PARAMS) {
            Map<String, String> def_ = new HashMap<>();
            def_.put("code", "");
            def_.put("name", name);
            qualityParams.add(def_);
        }

        Map<String, Object> params = new HashMap<>();
        params.put("action", "calculate");
        params.put("material_id", materialId != null ? materialId : "ALL");
        params.put("process_params", processParams);
        params.put("quality_params", qualityParams);
        params.put("joint_data", jointData);

        return params;
    }

    /**
     * 解析Python返回的相关性结果
     */
    private List<CorrelationResult> parseCorrelationResults(JsonNode result, String materialId) {
        List<CorrelationResult> results = new ArrayList<>();

        if (!result.has("detailed_results")) {
            log.error("Python返回结果格式错误: {}", result);
            return results;
        }

        JsonNode detailedResults = result.get("detailed_results");
        for (JsonNode item : detailedResults) {
            try {
                CorrelationResult cr = CorrelationResult.builder()
                        .processParam(item.get("process_param").asText())
                        .processParamCode(item.has("process_param_code") ? item.get("process_param_code").asText() : "")
                        .qualityParam(item.get("quality_param").asText())
                        .pearsonCoefficient(BigDecimal.valueOf(item.get("pearson_coefficient").asDouble()))
                        .pValue(BigDecimal.valueOf(item.get("p_value").asDouble()))
                        .sampleCount(item.get("sample_count").asInt())
                        .correlationStrength(item.get("correlation_strength").asText())
                        .build();
                results.add(cr);
            } catch (Exception e) {
                log.error("解析相关性结果项失败", e);
            }
        }

        log.info("解析到 {} 条相关性结果", results.size());
        return results;
    }

    /**
     * 获取8x10关联分析矩阵（表格形式）
     */
    public Map<String, Object> getCorrelationMatrixTable(String materialId) {
        List<CorrelationResult> results = calculateCorrelationMatrix(materialId);

        // 构建矩阵表格
        String[] processNames = getAllProcessParamNames();
        String[] qualityNames = TOP10_QUALITY_PARAMS;

        // 创建二维矩阵
        String[][] matrix = new String[processNames.length][qualityNames.length];

        for (CorrelationResult cr : results) {
            int pIdx = findIndex(processNames, cr.getProcessParam());
            int qIdx = findIndex(qualityNames, cr.getQualityParam());
            if (pIdx >= 0 && qIdx >= 0) {
                String coeff = cr.getPearsonCoefficient() != null ?
                        cr.getPearsonCoefficient().toPlainString() : "N/A";
                matrix[pIdx][qIdx] = coeff;
            }
        }

        Map<String, Object> table = new HashMap<>();
        table.put("process_params", processNames);
        table.put("quality_params", qualityNames);
        table.put("matrix", matrix);
        table.put("results", results);
        table.put("material_id", materialId);
        table.put("total_pairs", results.size());

        return table;
    }

    /**
     * 保存相关性分析结果到数据库
     */
    @Transactional
    public void saveCorrelationResults(List<CorrelationResult> results, String materialId) {
        for (CorrelationResult cr : results) {
            try {
                correlationAnalysisRepository.upsert(convertToEntity(cr, materialId));
            } catch (Exception e) {
                log.error("保存相关性结果失败", e);
            }
        }
    }

    /**
     * 获取所有工艺参数名称
     */
    private String[] getAllProcessParamNames() {
        String[] names = new String[PROCESS_PARAM_CODES.length];
        for (int i = 0; i < PROCESS_PARAM_CODES.length; i++) {
            names[i] = paramConfig.getParamName(PROCESS_PARAM_CODES[i]);
        }
        return names;
    }

    /**
     * 查找索引
     */
    private int findIndex(String[] array, String target) {
        for (int i = 0; i < array.length; i++) {
            if (array[i].equals(target)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * 转换为实体（简化版）
     */
    private CorrelationAnalysis convertToEntity(CorrelationResult cr, String materialId) {
        CorrelationAnalysis entity = new CorrelationAnalysis();
        entity.setMaterialId("ALL".equals(materialId) ? null : materialId);
        entity.setProcessParam(cr.getProcessParam());
        entity.setQualityParam(cr.getQualityParam());
        entity.setPearsonCoefficient(cr.getPearsonCoefficient());
        entity.setPValue(cr.getPValue());
        entity.setSampleCount(cr.getSampleCount());
        entity.setCorrelationStrength(cr.getCorrelationStrength());
        entity.setAnalysisType(materialId != null ? materialId : "ALL");
        return entity;
    }
}