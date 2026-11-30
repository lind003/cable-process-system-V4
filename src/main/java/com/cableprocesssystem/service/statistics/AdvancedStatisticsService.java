package com.cableprocesssystem.service.statistics;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cableprocesssystem.config.ProcessParameterConfig;
import com.cableprocesssystem.domain.entity.BatchRecord;
import com.cableprocesssystem.domain.entity.ProcessParameter;
import com.cableprocesssystem.domain.vo.ProcessVector;
import com.cableprocesssystem.domain.vo.PurityResult;
import com.cableprocesssystem.repository.BatchRecordRepository;
import com.cableprocesssystem.repository.ProcessParameterRepository;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdvancedStatisticsService {

    private final ProcessParameterConfig paramConfig;
    private final BatchRecordRepository batchRecordRepository;
    private final ProcessParameterRepository processParameterRepository;
    private final PurityCalculator purityCalculator;

    //  需求3：按物料品号统计工艺参数向量纯度

    /**
     * 获取指定物料品号的工艺参数向量纯度统计
     */
    public List<PurityResult> getMaterialVectorPurity(String materialId) {
        // 获取该物料的所有有效批次
        List<BatchRecord> batches = getBatchesByMaterial(materialId);

        // 提取所有工艺参数向量
        List<ProcessVector> vectors = extractVectorsFromBatches(batches);

        // 按物料品号分组计算纯度
        Map<String, List<ProcessVector>> grouped = Map.of(materialId, vectors);
        Map<String, List<PurityResult>> result = purityCalculator.calculateFromVectors(grouped);

        return result.getOrDefault(materialId, List.of());
    }

    /**
     * 获取所有物料品号的纯度统计
     */
    public Map<String, List<PurityResult>> getAllMaterialVectorPurity() {
        // 获取所有批次
        List<BatchRecord> allBatches = batchRecordRepository.selectList(null);

        // 按物料品号分组
        Map<String, List<BatchRecord>> batchesByMaterial = allBatches.stream()
                .collect(Collectors.groupingBy(BatchRecord::getMaterialId));

        // 提取每个物料的向量并计算纯度
        Map<String, List<ProcessVector>> groupedVectors = new HashMap<>();
        for (Map.Entry<String, List<BatchRecord>> entry : batchesByMaterial.entrySet()) {
            String materialId = entry.getKey();
            List<ProcessVector> vectors = extractVectorsFromBatches(entry.getValue());
            groupedVectors.put(materialId, vectors);
        }

        return purityCalculator.calculateFromVectors(groupedVectors);
    }

    //  需求4：统计生产次数

    /**
     * 统计指定物料品号的生产次数（不同批号数）
     */
    public long getProductionCountByMaterial(String materialId) {
        LambdaQueryWrapper<BatchRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BatchRecord::getMaterialId, materialId);
        return batchRecordRepository.selectCount(wrapper);
    }

    /**
     * 获取所有物料的生产次数
     */
    public Map<String, Long> getAllProductionCounts() {
        List<BatchRecord> allBatches = batchRecordRepository.selectList(null);
        return allBatches.stream()
                .collect(Collectors.groupingBy(
                        BatchRecord::getMaterialId,
                        Collectors.counting()
                ));
    }

    // = 需求5：工艺参数向量对应的生产次数

    /**
     * 获取指定物料品号的不同工艺参数向量及其生产次数
     * 返回格式：<物料品号、工艺参数向量、生产次数>
     */
    public List<VectorProductionCount> getVectorProductionCounts(String materialId) {
        List<PurityResult> purities = getMaterialVectorPurity(materialId);

        return purities.stream()
                .map(p -> VectorProductionCount.builder()
                        .materialId(materialId)
                        .vectorKey(p.getVectorKey())
                        .vector(p.getVector())
                        .productionCount(p.getCount())
                        .build())
                .collect(Collectors.toList());
    }

    @Data
    @Builder
    public static class VectorProductionCount {
        private String materialId;
        private String vectorKey;
        private ProcessVector vector;
        private Long productionCount;
    }

    //  需求6：按操机手统计纯度（复用需求3逻辑）

    // ========== 实验四删除的方法（操机手纯度统计） ==========
    // 以下方法已删除：
    // getOperatorVectorPurity(String operator)
    // getAllOperatorVectorPurity()
    // 原因：实验四去除"备注信息"处理需求，不再统计操机手纯度

    //  辅助方法
    private List<BatchRecord> getBatchesByMaterial(String materialId) {
        LambdaQueryWrapper<BatchRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BatchRecord::getMaterialId, materialId);
        return batchRecordRepository.selectList(wrapper);
    }

    /**
     * 从批次列表中提取工艺参数向量
     */
    private List<ProcessVector> extractVectorsFromBatches(List<BatchRecord> batches) {
        List<ProcessVector> vectors = new ArrayList<>();

        for (BatchRecord batch : batches) {
            // 获取该批次的所有工艺参数
            LambdaQueryWrapper<ProcessParameter> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(ProcessParameter::getBatchId, batch.getBatchId())
                    .eq(ProcessParameter::getIsValid, true);
            List<ProcessParameter> params = processParameterRepository.selectList(wrapper);

            // 构建ProcessVector
            ProcessVector vector = buildVectorFromParams(params, batch.getDeviceName());
            if (vector != null && isValidVector(vector)) {
                vectors.add(vector);
            }
        }

        return vectors;
    }

    /**
     * 构建工艺参数向量（使用统一配置）
     */
    private ProcessVector buildVectorFromParams(List<ProcessParameter> params, String deviceName) {
        Map<String, BigDecimal> paramMap = params.stream()
                .filter(p -> p.getParamValue() != null)
                .collect(Collectors.toMap(
                        ProcessParameter::getParamCode,
                        ProcessParameter::getParamValue
                ));

        // 使用统一配置获取必需参数
        Set<String> requiredCodes = paramConfig.getRequiredCodeSet();

        // 检查完整性
        if (!paramMap.keySet().containsAll(requiredCodes)) {
            return null;
        }

        // 使用配置构建向量
        return ProcessVector.builder()
                .cableDiameter(paramMap.get("254"))
                .sheathDiameter(paramMap.get("256"))
                .innerDie(paramMap.get("262"))
                .outerDie(paramMap.get("263"))
                .screwSpeed(paramMap.get("265"))
                .screwCurrent(paramMap.get("267"))
                .actualSpeed(paramMap.get("258"))
                .deviceName(deviceName)
                .build();
    }

    private boolean isValidVector(ProcessVector vector) {
        // 检查向量是否有效（关键字段不为空）
        return vector.getCableDiameter() != null &&
                vector.getSheathDiameter() != null &&
                vector.getInnerDie() != null &&
                vector.getOuterDie() != null &&
                vector.getScrewSpeed() != null &&
                vector.getScrewCurrent() != null &&
                vector.getActualSpeed() != null;
    }
    /**
     * 获取物料统计（使用配置）
     */
    public Map<String, Object> getMaterialStatistics(String materialId) {
        Map<String, Object> result = new HashMap<>();

        // 使用配置获取参数列表
        List<ProcessParameterConfig.ParamInfo> paramList = paramConfig.getParamList();

        // 为每个参数计算统计
        for (ProcessParameterConfig.ParamInfo paramInfo : paramList) {
            // 计算该参数的统计信息
            Map<String, Object> paramStats = calculateParamStats(materialId, paramInfo.getCode());
            result.put(paramInfo.getName(), paramStats);
        }

        return result;
    }

    /**
     * 计算指定物料和参数代码的统计信息
     *
     * @param materialId 物料品号
     * @param paramCode 参数代码（如 "254"）
     * @return 统计信息Map，包含 min, max, avg, count, stdDev 等
     */
    private Map<String, Object> calculateParamStats(String materialId, String paramCode) {
        Map<String, Object> stats = new HashMap<>();

        try {
            // 1. 获取该物料下的所有批次
            LambdaQueryWrapper<BatchRecord> batchWrapper = new LambdaQueryWrapper<>();
            batchWrapper.eq(BatchRecord::getMaterialId, materialId);
            List<BatchRecord> batches = batchRecordRepository.selectList(batchWrapper);

            if (batches.isEmpty()) {
                stats.put("count", 0);
                stats.put("min", null);
                stats.put("max", null);
                stats.put("avg", null);
                stats.put("stdDev", null);
                return stats;
            }

            // 2. 获取这些批次中指定参数的有效值
            List<Long> batchIds = batches.stream()
                    .map(BatchRecord::getBatchId)
                    .collect(Collectors.toList());

            LambdaQueryWrapper<ProcessParameter> paramWrapper = new LambdaQueryWrapper<>();
            paramWrapper.in(ProcessParameter::getBatchId, batchIds)
                    .eq(ProcessParameter::getParamCode, paramCode)
                    .eq(ProcessParameter::getIsValid, true);

            List<ProcessParameter> parameters = processParameterRepository.selectList(paramWrapper);

            // 3. 提取数值列表
            List<BigDecimal> values = parameters.stream()
                    .map(ProcessParameter::getParamValue)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());

            if (values.isEmpty()) {
                stats.put("count", 0);
                stats.put("min", null);
                stats.put("max", null);
                stats.put("avg", null);
                stats.put("stdDev", null);
                return stats;
            }

            // 4. 计算统计值
            BigDecimal min = values.stream().min(BigDecimal::compareTo).orElse(null);
            BigDecimal max = values.stream().max(BigDecimal::compareTo).orElse(null);
            BigDecimal avg = values.stream()
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(values.size()), 4,  RoundingMode.HALF_UP);

            // 计算标准差
            Double stdDev = null;
            if (values.size() > 1) {
                double avgDouble = avg.doubleValue();
                double sumSq = values.stream()
                        .mapToDouble(v -> Math.pow(v.doubleValue() - avgDouble, 2))
                        .sum();
                stdDev = Math.sqrt(sumSq / (values.size() - 1));
            }

            stats.put("count", values.size());
            stats.put("min", min);
            stats.put("max", max);
            stats.put("avg", avg);
            stats.put("stdDev", stdDev != null ? BigDecimal.valueOf(stdDev) : null);

            // 5. 添加参数配置信息
            stats.put("paramName", paramConfig.getParamName(paramCode));
            stats.put("unit", paramConfig.getUnit(paramCode));
            ProcessParameterConfig.Range range = paramConfig.getRange(paramCode);
            if (range != null) {
                stats.put("minAllowed", range.getMin());
                stats.put("maxAllowed", range.getMax());
            }

        } catch (Exception e) {
            log.error("计算参数统计失败: materialId={}, paramCode={}", materialId, paramCode, e);
            stats.put("error", e.getMessage());
        }

        return stats;
    }

}
