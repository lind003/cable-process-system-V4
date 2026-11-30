package com.cableprocesssystem.service.cleaning.decorator;

import com.cableprocesssystem.domain.vo.ParameterValue;
import com.cableprocesssystem.service.cleaning.DataCleaner;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 性能监控装饰器
 * 作用：统计清洗操作的调用次数和耗时
 */
@Slf4j
public class PerformanceMonitorDecorator extends DataCleanerDecorator {

    // 统计信息存储
    private static final Map<String, AtomicLong> callCounts = new ConcurrentHashMap<>();
    private static final Map<String, AtomicLong> totalTimeMs = new ConcurrentHashMap<>();

    public PerformanceMonitorDecorator(DataCleaner wrapped) {
        super(wrapped);
    }

    @Override
    public ParameterValue handle(ParameterValue parameter) {
        String cleanerType = wrapped.getClass().getSimpleName();
        long startTime = System.currentTimeMillis();

        try {
            return super.handle(parameter);
        } finally {
            long duration = System.currentTimeMillis() - startTime;

            // 更新统计信息
            callCounts.computeIfAbsent(cleanerType, k -> new AtomicLong()).incrementAndGet();
            totalTimeMs.computeIfAbsent(cleanerType, k -> new AtomicLong()).addAndGet(duration);

            // 慢操作告警（超过100ms）
            if (duration > 100) {
                log.warn("⚠️ 慢操作告警: {} 耗时 {}ms", cleanerType, duration);
            }
        }
    }

    /**
     * 输出性能统计报告
     */
    public static void printStats() {
        log.info("========== 清洗器性能统计报告 ==========");
        log.info("| 清洗器名称 | 调用次数 | 总耗时(ms) | 平均耗时(ms) |");
        log.info("|-----------|---------|-----------|-------------|");

        for (Map.Entry<String, AtomicLong> entry : callCounts.entrySet()) {
            String type = entry.getKey();
            long count = entry.getValue().get();
            long totalTime = totalTimeMs.getOrDefault(type, new AtomicLong()).get();
            double avgTime = count > 0 ? (double) totalTime / count : 0;

            log.info("| {} | {} | {} | {:.2f} |",
                    type, count, totalTime, avgTime);
        }
        log.info("========================================");
    }

    /**
     * 重置统计信息
     */
    public static void resetStats() {
        callCounts.clear();
        totalTimeMs.clear();
        log.info("性能统计已重置");
    }
}