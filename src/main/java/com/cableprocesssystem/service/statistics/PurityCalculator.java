package com.cableprocesssystem.service.statistics;

import com.cableprocesssystem.domain.vo.ProcessVector;
import com.cableprocesssystem.domain.vo.PurityResult;
import org.springframework.stereotype.Component;
import java.util.*;
import java.util.stream.Collectors;

@Component
public class PurityCalculator {

    /**
     * 通用纯度计算方法
     * 支持需求3（按物料品号）和需求6（按操机手）复用
     *
     * @param groupedData Map<分组key, Map<向量key, 出现次数>>
     * @return Map<分组key, 按纯度排序的结果列表>
     */
    public <T> Map<T, List<PurityResult>> calculatePurity(
            Map<T, Map<String, Long>> groupedData) {

        Map<T, List<PurityResult>> result = new HashMap<>();

        for (Map.Entry<T, Map<String, Long>> entry : groupedData.entrySet()) {
            T groupKey = entry.getKey();
            Map<String, Long> vectorCounts = entry.getValue();

            long totalRecords = vectorCounts.values().stream()
                    .mapToLong(Long::longValue).sum();
            long distinctVectors = vectorCounts.size();

            List<PurityResult> purities = vectorCounts.entrySet().stream()
                    .map(e -> {
                        String vectorKey = e.getKey();
                        Long count = e.getValue();

                        return PurityResult.builder()
                                .vectorKey(vectorKey)
                                .vector(ProcessVector.fromVectorKey(vectorKey))
                                .count(count)
                                .purity((double) count / totalRecords)
                                .distinctVectors(distinctVectors)
                                .totalRecords(totalRecords)
                                .build();
                    })
                    .sorted(Comparator.comparing(PurityResult::getCount).reversed())
                    .collect(Collectors.toList());

            result.put(groupKey, purities);
        }

        return result;
    }

    /**
     * 从ProcessVector列表直接计算（简化版）
     */
    public <T> Map<T, List<PurityResult>> calculateFromVectors(
            Map<T, List<ProcessVector>> groupedVectors) {

        Map<T, Map<String, Long>> groupedData = new HashMap<>();

        for (Map.Entry<T, List<ProcessVector>> entry : groupedVectors.entrySet()) {
            T key = entry.getKey();
            Map<String, Long> vectorCounts = entry.getValue().stream()
                    .collect(Collectors.groupingBy(
                            ProcessVector::toVectorKey,
                            Collectors.counting()
                    ));
            groupedData.put(key, vectorCounts);
        }

        return calculatePurity(groupedData);
    }
}