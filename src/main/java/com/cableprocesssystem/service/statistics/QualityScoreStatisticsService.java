package com.cableprocesssystem.service.statistics;

import com.cableprocesssystem.domain.entity.BatchRecord;
import com.cableprocesssystem.domain.entity.QualityInspection;
import com.cableprocesssystem.domain.vo.ProcessVector;
import com.cableprocesssystem.domain.vo.PurityResult;
import com.cableprocesssystem.repository.BatchRecordRepository;
import com.cableprocesssystem.repository.QualityInspectionRepository;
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
public class QualityScoreStatisticsService {

    private final QualityInspectionRepository inspectionRepository;
    private final BatchRecordRepository batchRecordRepository;
    private final AdvancedStatisticsService advancedStatisticsService;

    /**
     * 为每个物料品号统计质检评分
     *
     * 评分标准：
     * - 定量IsOK百分比：定量参数中IsOK=True的比例
     * - 定性IsOK百分比：定性参数中IsOK=True的比例
     * - 综合评分 = 定量IsOK% × 0.6 + 定性IsOK% × 0.4
     */
    public Map<String, List<MaterialQualityScore>> getMaterialQualityScores() {
        // 1. 获取所有批次，按物料品号分组
        List<BatchRecord> allBatches = batchRecordRepository.selectList(null);
        Map<String, List<BatchRecord>> batchesByMaterial = allBatches.stream()
                .collect(Collectors.groupingBy(BatchRecord::getMaterialId));

        Map<String, List<MaterialQualityScore>> result = new HashMap<>();

        for (Map.Entry<String, List<BatchRecord>> entry : batchesByMaterial.entrySet()) {
            String materialId = entry.getKey();
            List<BatchRecord> batches = entry.getValue();

            // 2. 获取该物料下每个批次的质检统计
            Map<String, BatchQualityStats> batchStatsMap = new HashMap<>();
            for (BatchRecord batch : batches) {
                BatchQualityStats stats = calculateBatchQualityStats(batch.getBatchNo());
                if (stats != null && stats.getTotalCount() > 0) {
                    batchStatsMap.put(batch.getBatchNo(), stats);
                }
            }

            if (batchStatsMap.isEmpty()) {
                continue;
            }

            // 3. 获取工艺参数向量及其纯度
            List<PurityResult> purities = advancedStatisticsService.getMaterialVectorPurity(materialId);

            // 4. 关联向量与质检统计
            List<MaterialQualityScore> scores = new ArrayList<>();

            for (PurityResult purity : purities) {
                // 找到该向量对应的批次的质检统计
                // 注意：实际需要根据向量特征匹配批次，这里简化处理
                double totalQuantitativeOkRate = 0.0;
                double totalQualitativeOkRate = 0.0;
                int matchedCount = 0;

                for (BatchQualityStats stats : batchStatsMap.values()) {
                    // 简化：假设每个批次对应一个向量
                    totalQuantitativeOkRate += stats.getQuantitativeOkRate();
                    totalQualitativeOkRate += stats.getQualitativeOkRate();
                    matchedCount++;
                }

                if (matchedCount > 0) {
                    totalQuantitativeOkRate /= matchedCount;
                    totalQualitativeOkRate /= matchedCount;
                }

                MaterialQualityScore score = MaterialQualityScore.builder()
                        .vectorKey(purity.getVectorKey())
                        .vector(purity.getVector())
                        .productionCount(purity.getCount())
                        .purity(purity.getPurity())
                        .quantitativeOkRate(totalQuantitativeOkRate)
                        .qualitativeOkRate(totalQualitativeOkRate)
                        .compositeScore(calculateCompositeScore(totalQuantitativeOkRate, totalQualitativeOkRate))
                        .build();

                scores.add(score);
            }

            // 5. 按综合评分降序排序
            scores.sort((a, b) -> Double.compare(b.getCompositeScore(), a.getCompositeScore()));

            result.put(materialId, scores);
        }

        return result;
    }

    /**
     * 计算单个批次的质检统计
     */
    private BatchQualityStats calculateBatchQualityStats(String batchNo) {
        List<QualityInspection> inspections = inspectionRepository.findByBatchNo(batchNo);
        if (inspections.isEmpty()) {
            return null;
        }

        long quantitativeCount = inspections.stream()
                .filter(i -> Boolean.TRUE.equals(i.getIsQuantitative()))
                .count();
        long qualitativeCount = inspections.size() - quantitativeCount;

        long quantitativeOkCount = inspections.stream()
                .filter(i -> Boolean.TRUE.equals(i.getIsQuantitative()) && Boolean.TRUE.equals(i.getIsOk()))
                .count();
        long qualitativeOkCount = inspections.stream()
                .filter(i -> !Boolean.TRUE.equals(i.getIsQuantitative()) && Boolean.TRUE.equals(i.getIsOk()))
                .count();

        double quantitativeOkRate = quantitativeCount == 0 ? 1.0 :
                (double) quantitativeOkCount / quantitativeCount;
        double qualitativeOkRate = qualitativeCount == 0 ? 1.0 :
                (double) qualitativeOkCount / qualitativeCount;

        return BatchQualityStats.builder()
                .batchNo(batchNo)
                .totalCount(inspections.size())
                .quantitativeCount(quantitativeCount)
                .qualitativeCount(qualitativeCount)
                .quantitativeOkCount(quantitativeOkCount)
                .qualitativeOkCount(qualitativeOkCount)
                .quantitativeOkRate(quantitativeOkRate)
                .qualitativeOkRate(qualitativeOkRate)
                .build();
    }

    /**
     * 计算综合评分
     * 权重可配置：定量OK率权重0.6，定性OK率权重0.4
     */
    private double calculateCompositeScore(double quantitativeOkRate, double qualitativeOkRate) {
        return quantitativeOkRate * 0.6 + qualitativeOkRate * 0.4;
    }

    /**
     * 找出前N个质检评分最高的工艺参数向量
     */
    public List<MaterialQualityScore> getTopNQualityVectors(String materialId, int n) {
        Map<String, List<MaterialQualityScore>> allScores = getMaterialQualityScores();
        List<MaterialQualityScore> scores = allScores.getOrDefault(materialId, new ArrayList<>());
        return scores.stream().limit(n).collect(Collectors.toList());
    }

    /**
     * 获取所有物料品号的质检评分汇总
     */
    public List<MaterialSummary> getMaterialSummary() {
        Map<String, List<MaterialQualityScore>> allScores = getMaterialQualityScores();
        List<MaterialSummary> summaries = new ArrayList<>();

        for (Map.Entry<String, List<MaterialQualityScore>> entry : allScores.entrySet()) {
            String materialId = entry.getKey();
            List<MaterialQualityScore> scores = entry.getValue();

            if (scores.isEmpty()) continue;

            // 计算该物料的平均质检评分
            double avgQuantitativeOk = scores.stream()
                    .mapToDouble(MaterialQualityScore::getQuantitativeOkRate)
                    .average()
                    .orElse(0.0);
            double avgQualitativeOk = scores.stream()
                    .mapToDouble(MaterialQualityScore::getQualitativeOkRate)
                    .average()
                    .orElse(0.0);

            summaries.add(MaterialSummary.builder()
                    .materialId(materialId)
                    .totalVectors(scores.size())
                    .avgQuantitativeOkRate(avgQuantitativeOk)
                    .avgQualitativeOkRate(avgQualitativeOk)
                    .avgCompositeScore(calculateCompositeScore(avgQuantitativeOk, avgQualitativeOk))
                    .topVector(scores.get(0))
                    .build());
        }

        // 按综合评分排序
        summaries.sort((a, b) -> Double.compare(b.getAvgCompositeScore(), a.getAvgCompositeScore()));

        return summaries;
    }

    // ========== 内部类 ==========

    @lombok.Data
    @lombok.Builder
    public static class BatchQualityStats {
        private String batchNo;
        private long totalCount;
        private long quantitativeCount;
        private long qualitativeCount;
        private long quantitativeOkCount;
        private long qualitativeOkCount;
        private double quantitativeOkRate;
        private double qualitativeOkRate;
    }

    @lombok.Data
    @lombok.Builder
    public static class MaterialQualityScore {
        private String vectorKey;
        private ProcessVector vector;
        private Long productionCount;
        private double purity;
        private double quantitativeOkRate;
        private double qualitativeOkRate;
        private double compositeScore;
    }

    @lombok.Data
    @lombok.Builder
    public static class MaterialSummary {
        private String materialId;
        private int totalVectors;
        private double avgQuantitativeOkRate;
        private double avgQualitativeOkRate;
        private double avgCompositeScore;
        private MaterialQualityScore topVector;
    }
}