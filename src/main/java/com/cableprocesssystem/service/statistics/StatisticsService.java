package com.cableprocesssystem.service.statistics;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cableprocesssystem.domain.entity.BatchRecord;
import com.cableprocesssystem.domain.entity.Material;
import com.cableprocesssystem.domain.entity.ProcessParameter;
import com.cableprocesssystem.repository.BatchRecordRepository;
import com.cableprocesssystem.repository.MaterialRepository;
import com.cableprocesssystem.repository.ProcessParameterRepository;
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
public class StatisticsService {

    private final BatchRecordRepository batchRecordRepository;
    private final MaterialRepository materialRepository;
    private final ProcessParameterRepository processParameterRepository;

    /**
     * 获取物料品号的工艺参数统计
     */
    public Map<String, Object> getParamStatisticsByMaterial(String materialId) {
        Map<String, Object> result = new HashMap<>();

        // 获取物料信息
        Material material = materialRepository.selectById(materialId);
        if (material == null) {
            throw new IllegalArgumentException("物料品号不存在: " + materialId);
        }
        result.put("material", material);

        // 获取该物料下的所有批次
        LambdaQueryWrapper<BatchRecord> batchWrapper = new LambdaQueryWrapper<>();
        batchWrapper.eq(BatchRecord::getMaterialId, materialId);
        List<BatchRecord> batches = batchRecordRepository.selectList(batchWrapper);
        result.put("batchCount", batches.size());

        // 获取所有参数
        List<Long> batchIds = batches.stream().map(BatchRecord::getBatchId).collect(Collectors.toList());
        if (batchIds.isEmpty()) {
            result.put("parameters", Collections.emptyMap());
            return result;
        }

        LambdaQueryWrapper<ProcessParameter> paramWrapper = new LambdaQueryWrapper<>();
        paramWrapper.in(ProcessParameter::getBatchId, batchIds);
        List<ProcessParameter> parameters = processParameterRepository.selectList(paramWrapper);

        // 按参数名分组统计
        Map<String, ParamStatistics> statsMap = new HashMap<>();
        for (ProcessParameter param : parameters) {
            if (param.getParamValue() == null || !Boolean.TRUE.equals(param.getIsValid())) {
                continue;
            }

            String paramName = param.getParamName();
            ParamStatistics stats = statsMap.computeIfAbsent(paramName, k -> new ParamStatistics());
            stats.addValue(param.getParamValue());
        }

        result.put("parameters", statsMap);
        return result;
    }

    /**
     * 获取所有物料的统计概览
     */
    public List<Map<String, Object>> getAllMaterialStatistics() {
        List<Material> materials = materialRepository.selectList(null);
        List<Map<String, Object>> result = new ArrayList<>();

        for (Material material : materials) {
            Map<String, Object> stats = getParamStatisticsByMaterial(material.getMaterialId());
            result.add(stats);
        }
        return result;
    }

    /**
     * 获取工艺参数的分布区间统计
     */
    public Map<String, Object> getParamDistribution(String materialId, String paramName, int bucketCount) {
        Map<String, Object> result = new HashMap<>();

        // 获取物料
        Material material = materialRepository.selectById(materialId);
        if (material == null) {
            throw new IllegalArgumentException("物料品号不存在: " + materialId);
        }
        result.put("material", material);
        result.put("paramName", paramName);

        // 获取该物料下所有批次的指定参数
        LambdaQueryWrapper<BatchRecord> batchWrapper = new LambdaQueryWrapper<>();
        batchWrapper.eq(BatchRecord::getMaterialId, materialId);
        List<BatchRecord> batches = batchRecordRepository.selectList(batchWrapper);

        List<Long> batchIds = batches.stream().map(BatchRecord::getBatchId).collect(Collectors.toList());
        if (batchIds.isEmpty()) {
            result.put("distribution", Collections.emptyList());
            return result;
        }

        LambdaQueryWrapper<ProcessParameter> paramWrapper = new LambdaQueryWrapper<>();
        paramWrapper.in(ProcessParameter::getBatchId, batchIds)
                .eq(ProcessParameter::getParamName, paramName)
                .eq(ProcessParameter::getIsValid, true);
        List<ProcessParameter> parameters = processParameterRepository.selectList(paramWrapper);

        // 提取数值
        List<BigDecimal> values = parameters.stream()
                .map(ProcessParameter::getParamValue)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        if (values.isEmpty()) {
            result.put("distribution", Collections.emptyList());
            result.put("count", 0);
            return result;
        }

        // 计算分布区间
        BigDecimal min = values.stream().min(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        BigDecimal max = values.stream().max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        BigDecimal range = max.subtract(min);
        BigDecimal bucketSize = range.divide(BigDecimal.valueOf(bucketCount), 2, RoundingMode.HALF_UP);

        List<Map<String, Object>> distribution = new ArrayList<>();
        for (int i = 0; i < bucketCount; i++) {
            BigDecimal lower = min.add(bucketSize.multiply(BigDecimal.valueOf(i)));
            BigDecimal upper = min.add(bucketSize.multiply(BigDecimal.valueOf(i + 1)));

            final BigDecimal finalLower = lower;
            final BigDecimal finalUpper = upper;
            int finalI = i;
            long count = values.stream()
                    .filter(v -> v.compareTo(finalLower) >= 0 &&
                            (finalI == bucketCount - 1 ? v.compareTo(finalUpper) <= 0 : v.compareTo(finalUpper) < 0))
                    .count();

            Map<String, Object> bucket = new HashMap<>();
            bucket.put("range", String.format("[%s, %s)", lower, upper));
            bucket.put("count", count);
            bucket.put("percentage", BigDecimal.valueOf(count).multiply(BigDecimal.valueOf(100))
                    .divide(BigDecimal.valueOf(values.size()), 2, RoundingMode.HALF_UP));
            distribution.add(bucket);
        }

        result.put("distribution", distribution);
        result.put("totalCount", values.size());
        result.put("min", min);
        result.put("max", max);
        result.put("avg", values.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(values.size()), 2, RoundingMode.HALF_UP));

        return result;
    }

    /**
     * 参数统计内部类
     */
    private static class ParamStatistics {
        private final List<BigDecimal> values = new ArrayList<>();

        void addValue(BigDecimal value) {
            if (value != null) {
                values.add(value);
            }
        }

        public BigDecimal getMin() {
            return values.stream().min(BigDecimal::compareTo).orElse(null);
        }

        public BigDecimal getMax() {
            return values.stream().max(BigDecimal::compareTo).orElse(null);
        }

        public BigDecimal getAvg() {
            if (values.isEmpty()) return null;
            return values.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(values.size()), 4, RoundingMode.HALF_UP);
        }

        public BigDecimal getStdDev() {
            if (values.size() < 2) return null;
            BigDecimal avg = getAvg();
            double sumSq = values.stream()
                    .mapToDouble(v -> Math.pow(v.subtract(avg).doubleValue(), 2))
                    .sum();
            double stdDev = Math.sqrt(sumSq / (values.size() - 1));
            return BigDecimal.valueOf(stdDev);
        }

        public int getCount() {
            return values.size();
        }

        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("count", getCount());
            map.put("min", getMin());
            map.put("max", getMax());
            map.put("avg", getAvg());
            map.put("stdDev", getStdDev());
            return map;
        }
    }
}