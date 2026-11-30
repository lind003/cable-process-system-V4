package com.cableprocesssystem.controller;

import com.cableprocesssystem.domain.vo.CorrelationResult;
import com.cableprocesssystem.domain.vo.RegressionResult;
import com.cableprocesssystem.service.statistics.CorrelationAnalysisService;
import com.cableprocesssystem.service.statistics.RegressionPredictionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * 实验四核心API控制器
 * 提供相关性和回归分析的REST接口
 */
@Slf4j
@RestController
@RequestMapping("/api/v4/analysis")
@RequiredArgsConstructor
public class CorrelationRegressionController {

    private final CorrelationAnalysisService correlationAnalysisService;
    private final RegressionPredictionService regressionPredictionService;

    // ==================== 相关性分析API ====================

    /**
     * 计算8x10关联分析表
     *
     * @param materialId 物料品号（可选，不传则分析所有物料）
     * @return 相关性结果列表
     */
    @GetMapping("/correlation/matrix")
    public ResponseEntity<?> calculateCorrelationMatrix(
            @RequestParam(name = "materialId", required = false) String materialId) {
        log.info("API: 计算关联分析矩阵, materialId={}", materialId);

        try {
            List<CorrelationResult> results = correlationAnalysisService
                    .calculateCorrelationMatrix(materialId);

            if (results.isEmpty()) {
                return ResponseEntity.ok(Map.of(
                        "status", "warning",
                        "message", "联合数据为空，无法计算相关性。请确保工序记录和品质检验数据有足够共同批号。",
                        "data", Collections.emptyList()
                ));
            }

            return ResponseEntity.ok(Map.of(
                    "status", "success",
                    "materialId", materialId != null ? materialId : "ALL",
                    "totalPairs", results.size(),
                    "data", results
            ));

        } catch (Exception e) {
            log.error("计算关联分析矩阵失败", e);
            return ResponseEntity.internalServerError().body(Map.of(
                    "status", "error",
                    "message", "计算失败: " + e.getMessage()
            ));
        }
    }

    /**
     * 获取8x10关联分析矩阵表格
     */
    @GetMapping("/correlation/table")
    public ResponseEntity<?> getCorrelationTable(
            @RequestParam(name = "materialId", required = false) String materialId) {
        log.info("API: 获取关联分析表格, materialId={}", materialId);

        try {
            Map<String, Object> table = correlationAnalysisService
                    .getCorrelationMatrixTable(materialId);

            return ResponseEntity.ok(Map.of(
                    "status", "success",
                    "data", table
            ));

        } catch (Exception e) {
            log.error("获取关联分析表格失败", e);
            return ResponseEntity.internalServerError().body(Map.of(
                    "status", "error",
                    "message", e.getMessage()
            ));
        }
    }

    // ==================== 回归预测API ====================

    /**
     * 训练单个回归模型
     */
    @PostMapping("/regression/train")
    public ResponseEntity<?> trainRegressionModel(
            @RequestParam(name = "targetParam") String targetParam,
            @RequestParam(name = "includeMaterialId", required = false, defaultValue = "false") boolean includeMaterialId) {
        log.info("API: 训练回归模型, targetParam={}", targetParam);

        try {
            RegressionResult result = regressionPredictionService
                    .trainModel(targetParam, includeMaterialId);

            if (result == null) {
                return ResponseEntity.ok(Map.of(
                        "status", "warning",
                        "message", "训练失败：数据不足或Python环境未配置"
                ));
            }

            return ResponseEntity.ok(Map.of(
                    "status", "success",
                    "data", result
            ));

        } catch (Exception e) {
            log.error("训练回归模型失败", e);
            return ResponseEntity.internalServerError().body(Map.of(
                    "status", "error",
                    "message", e.getMessage()
            ));
        }
    }

    /**
     * 训练Top5全部回归模型
     */
    @PostMapping("/regression/train-all")
    public ResponseEntity<?> trainAllModels(
            @RequestParam(name = "includeMaterialId", required = false, defaultValue = "false") boolean includeMaterialId) {
        log.info("API: 训练Top5全部回归模型");

        try {
            List<RegressionResult> results = regressionPredictionService
                    .trainAllModels(includeMaterialId);

            Map<String, Object> summary = regressionPredictionService.getModelSummary(results);

            return ResponseEntity.ok(Map.of(
                    "status", "success",
                    "summary", summary,
                    "details", results
            ));

        } catch (Exception e) {
            log.error("批量训练回归模型失败", e);
            return ResponseEntity.internalServerError().body(Map.of(
                    "status", "error",
                    "message", e.getMessage()
            ));
        }
    }

    /**
     * 获取支持的Top5预测目标字段
     */
    @GetMapping("/regression/targets")
    public ResponseEntity<?> getTargetParams() {
        List<String> targets = regressionPredictionService.getTop5TargetParams();
        return ResponseEntity.ok(Map.of(
                "status", "success",
                "targets", targets
        ));
    }

    /**
     * 系统健康检查
     */
    @GetMapping("/health")
    public ResponseEntity<?> healthCheck() {
        Map<String, Object> status = new HashMap<>();
        status.put("java_backend", "ok");

        // 检查Python环境
        boolean pythonOk = false;
        try {
            pythonOk = regressionPredictionService.getTop5TargetParams() != null;
        } catch (Exception e) {
            // 忽略
        }
        status.put("python_bridge", pythonOk ? "ok" : "not_configured");

        return ResponseEntity.ok(status);
    }
}