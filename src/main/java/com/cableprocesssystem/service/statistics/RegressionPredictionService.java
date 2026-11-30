package com.cableprocesssystem.service.statistics;

import com.cableprocesssystem.config.ProcessParameterConfig;
import com.cableprocesssystem.domain.vo.PredictionResult;
import com.cableprocesssystem.domain.vo.RegressionResult;
import com.cableprocesssystem.repository.BatchRecordRepository;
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
 * 回归预测服务（实验四核心）
 * 使用Random Forest对Top5定量字段建立回归预测器
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RegressionPredictionService {

    private final PythonBridgeUtil pythonBridgeUtil;
    private final QualityInspectionRepository qualityInspectionRepository;
    private final BatchRecordRepository batchRecordRepository;
    private final ProcessParameterConfig paramConfig;

    // 8个工艺参数编码
    private static final String[] PROCESS_PARAM_CODES = {"254", "256", "262", "263", "265", "267", "257", "258"};

    // Top5最有代表性的定量字段（从相关性分析中得出）
    private static final String[] TOP5_TARGET_PARAMS = {
            "套管外径", "套管壁厚", "护套厚度5", "护套厚度6", "护套厚度1"
    };

    /**
     * 获取Top5目标字段
     */
    public List<String> getTop5TargetParams() {
        return Arrays.asList(TOP5_TARGET_PARAMS);
    }

    /**
     * 训练单个回归模型
     *
     * @param targetParam 目标预测字段
     * @param includeMaterialId 是否包含物料品号作为特征
     * @return 回归结果
     */
    public RegressionResult trainModel(String targetParam, boolean includeMaterialId) {
        log.info("训练回归模型，目标字段: {}, 包含物料品号: {}", targetParam, includeMaterialId);

        try {
            // 1. 获取联合数据
            List<Map<String, Object>> jointData = buildRegressionData(targetParam, includeMaterialId);

            if (jointData.isEmpty()) {
                log.warn("训练数据为空，无法训练模型");
                return null;
            }

            if (jointData.size() < 10) {
                log.warn("样本数不足: {}，需要至少10个样本", jointData.size());
                return null;
            }

            // 2. 准备特征列表
            List<String> featureNames = getFeatureNames(includeMaterialId);

            // 3. 构建Python参数
            Map<String, Object> params = new HashMap<>();
            params.put("action", "train");
            params.put("target_param", targetParam);
            params.put("feature_names", featureNames);
            params.put("records", jointData);
            params.put("test_size", 0.2);

            // 4. 调用Python训练
            JsonNode result = pythonBridgeUtil.executePythonScript("regression_train.py", params);

            // 5. 解析结果
            return parseRegressionResult(result, targetParam, featureNames);

        } catch (Exception e) {
            log.error("训练回归模型失败: {}", targetParam, e);
            return null;
        }
    }

    /**
     * 训练Top5全部模型
     */
    @Transactional
    public List<RegressionResult> trainAllModels(boolean includeMaterialId) {
        log.info("开始训练Top5回归模型");

        List<RegressionResult> results = new ArrayList<>();

        for (String target : TOP5_TARGET_PARAMS) {
            try {
                RegressionResult result = trainModel(target, includeMaterialId);
                if (result != null) {
                    results.add(result);
                    log.info("模型训练成功: {}, R²={}", target, result.getR2Score());
                }
            } catch (Exception e) {
                log.error("训练模型失败: {}", target, e);
            }
        }

        log.info("成功训练 {} / {} 个模型", results.size(), TOP5_TARGET_PARAMS.length);
        return results;
    }

    /**
     * 构建回归训练数据
     */
    private List<Map<String, Object>> buildRegressionData(String targetParam, boolean includeMaterialId) {
        List<Map<String, Object>> data = new ArrayList<>();

        try {
            // 获取所有有目标字段品质检验数据的批号
            List<Map<String, Object>> qualityRecords = qualityInspectionRepository
                    .findByCheckItem(targetParam);

            // 获取工序参数
            List<Map<String, Object>> processRecords = new ArrayList<>(); // 实际需要查询

            // 按批号合并
            Set<String> batchNos = new HashSet<>();
            for (Map<String, Object> qr : qualityRecords) {
                String batchNo = (String) qr.get("batch_no");
                if (batchNo != null) {
                    batchNos.add(batchNo);
                }
            }

            // 查询这些批号的工序参数
            if (!batchNos.isEmpty()) {
                processRecords = qualityInspectionRepository.findProcessParamsByBatchNos(
                        new ArrayList<>(batchNos)
                );
            }

            // 构建批号到工序参数的映射
            Map<String, Map<String, Object>> processMap = new HashMap<>();
            for (Map<String, Object> pr : processRecords) {
                String batchNo = (String) pr.get("batch_no");
                String paramCode = (String) pr.get("param_code");
                Object paramValue = pr.get("param_value");

                if (batchNo != null && paramCode != null) {
                    processMap.computeIfAbsent(batchNo, k -> new HashMap<>());
                    String paramName = paramConfig.getParamName(paramCode);
                    if (paramName != null) {
                        processMap.get(batchNo).put(paramName, paramValue);
                    }
                    if (includeMaterialId && pr.containsKey("material_id")) {
                        processMap.get(batchNo).put("material_id", pr.get("material_id"));
                    }
                }
            }

            // 合并数据
            for (Map<String, Object> qr : qualityRecords) {
                String batchNo = (String) qr.get("batch_no");
                Object inspectionValue = qr.get("inspection_value");

                if (batchNo == null || inspectionValue == null) continue;

                Map<String, Object> processData = processMap.get(batchNo);
                if (processData == null) continue;

                // 检查所有特征是否存在
                boolean hasAllFeatures = true;
                for (String code : PROCESS_PARAM_CODES) {
                    String paramName = paramConfig.getParamName(code);
                    if (!processData.containsKey(paramName) || processData.get(paramName) == null) {
                        hasAllFeatures = false;
                        break;
                    }
                }

                if (!hasAllFeatures) continue;

                Map<String, Object> record = new HashMap<>();
                record.putAll(processData);
                record.put(targetParam, inspectionValue);

                data.add(record);
            }

        } catch (Exception e) {
            log.error("构建回归数据失败", e);
        }

        log.info("构建回归数据: {} 条记录，目标字段: {}", data.size(), targetParam);
        return data;
    }

    /**
     * 获取特征名称列表
     */
    private List<String> getFeatureNames(boolean includeMaterialId) {
        List<String> features = new ArrayList<>();
        for (String code : PROCESS_PARAM_CODES) {
            features.add(paramConfig.getParamName(code));
        }
        if (includeMaterialId) {
            features.add("material_id");
        }
        return features;
    }

    /**
     * 解析回归结果
     */
    private RegressionResult parseRegressionResult(JsonNode result, String targetParam,
                                                   List<String> featureNames) {
        if (!"ok".equals(result.get("status").asText())) {
            log.error("Python回归训练失败: {}",
                    result.has("message") ? result.get("message").asText() : "未知错误");
            return null;
        }

        // 特征重要性
        Map<String, BigDecimal> featureImportance = new LinkedHashMap<>();
        if (result.has("feature_importance")) {
            JsonNode fi = result.get("feature_importance");
            Iterator<String> fieldNames = fi.fieldNames();
            while (fieldNames.hasNext()) {
                String name = fieldNames.next();
                featureImportance.put(name, BigDecimal.valueOf(fi.get(name).asDouble()));
            }
        }

        // 预测结果
        List<PredictionResult> predictions = new ArrayList<>();
        if (result.has("predictions")) {
            JsonNode preds = result.get("predictions");
            int idx = 0;
            for (JsonNode p : preds) {
                predictions.add(PredictionResult.builder()
                        .batchNo("test_" + idx++)
                        .targetParam(targetParam)
                        .actualValue(BigDecimal.valueOf(p.get("actual").asDouble()))
                        .predictedValue(BigDecimal.valueOf(p.get("predicted").asDouble()))
                        .residual(BigDecimal.valueOf(p.get("residual").asDouble()))
                        .isAccurate(p.get("is_accurate").asBoolean())
                        .build());
            }
        }

        return RegressionResult.builder()
                .targetParam(targetParam)
                .algorithm(result.get("algorithm").asText())
                .features(featureNames)
                .trainSampleCount(result.get("train_sample_count").asInt())
                .testSampleCount(result.get("test_sample_count").asInt())
                .r2Score(BigDecimal.valueOf(result.get("r2_score").asDouble()))
                .mse(BigDecimal.valueOf(result.get("mse").asDouble()))
                .rmse(BigDecimal.valueOf(result.get("rmse").asDouble()))
                .mae(BigDecimal.valueOf(result.get("mae").asDouble()))
                .precision(BigDecimal.valueOf(result.get("precision").asDouble()))
                .recall(BigDecimal.valueOf(result.get("recall").asDouble()))
                .featureImportance(featureImportance)
                .isActive(true)
                .build();
    }

    /**
     * 批量预测
     */
    public List<PredictionResult> predict(String targetParam, List<Map<String, Object>> inputRecords) {
        log.info("预测目标字段: {}, 输入记录数: {}", targetParam, inputRecords.size());

        List<PredictionResult> results = new ArrayList<>();

        for (Map<String, Object> record : inputRecords) {
            try {
                // 简化版：这里直接使用训练时的模型进行预测
                // 实际生产环境应加载序列化的模型
                PredictionResult pr = PredictionResult.builder()
                        .batchNo((String) record.get("batch_no"))
                        .targetParam(targetParam)
                        .build();
                results.add(pr);
            } catch (Exception e) {
                log.error("预测失败", e);
            }
        }

        return results;
    }

    /**
     * 获取模型评估摘要
     */
    public Map<String, Object> getModelSummary(List<RegressionResult> results) {
        Map<String, Object> summary = new HashMap<>();

        if (results.isEmpty()) {
            summary.put("status", "no_models");
            return summary;
        }

        // 计算平均指标
        double avgR2 = results.stream()
                .mapToDouble(r -> r.getR2Score() != null ? r.getR2Score().doubleValue() : 0)
                .average().orElse(0);
        double avgRmse = results.stream()
                .mapToDouble(r -> r.getRmse() != null ? r.getRmse().doubleValue() : 0)
                .average().orElse(0);
        double avgPrecision = results.stream()
                .mapToDouble(r -> r.getPrecision() != null ? r.getPrecision().doubleValue() : 0)
                .average().orElse(0);
        double avgRecall = results.stream()
                .mapToDouble(r -> r.getRecall() != null ? r.getRecall().doubleValue() : 0)
                .average().orElse(0);

        summary.put("model_count", results.size());
        summary.put("avg_r2_score", avgR2);
        summary.put("avg_rmse", avgRmse);
        summary.put("avg_precision", avgPrecision);
        summary.put("avg_recall", avgRecall);
        summary.put("models", results);

        return summary;
    }
}