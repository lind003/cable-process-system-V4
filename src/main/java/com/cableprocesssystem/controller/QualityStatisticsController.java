package com.cableprocesssystem.controller;

import com.cableprocesssystem.service.facade.QualityInspectionService;
import com.cableprocesssystem.service.statistics.QualityScoreStatisticsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/quality")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class QualityStatisticsController {

    private final QualityInspectionService inspectionService;
    private final QualityScoreStatisticsService scoreService;

    /**
     * 上传品质检验Excel
     */
    @PostMapping("/upload")
    public ResponseEntity<QualityInspectionService.ImportResult> uploadQualityInspection(
            @RequestParam("file") MultipartFile file) {
        log.info("收到品质检验文件: {}", file.getOriginalFilename());
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        try {
            QualityInspectionService.ImportResult result =
                    inspectionService.importQualityInspection(
                            file.getInputStream(),
                            file.getOriginalFilename());
            log.info("品质数据导入完成：总数={}, 无效记录数={}", result.getTotalCount(), result.getInvalidCount());
            return ResponseEntity.ok(result);
        } catch (IOException e) {
            log.error("文件读取失败", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 获取所有物料品号的质检评分
     */
    @GetMapping("/scores")
    public ResponseEntity<Map<String, List<QualityScoreStatisticsService.MaterialQualityScore>>>
    getAllQualityScores() {
        return ResponseEntity.ok(scoreService.getMaterialQualityScores());
    }

    /**
     * 获取指定物料品号的质检评分
     */
    @GetMapping("/scores/{materialId}")
    public ResponseEntity<List<QualityScoreStatisticsService.MaterialQualityScore>>
    getMaterialQualityScores(@PathVariable String materialId) {
        Map<String, List<QualityScoreStatisticsService.MaterialQualityScore>> allScores =
                scoreService.getMaterialQualityScores();
        return ResponseEntity.ok(allScores.getOrDefault(materialId, List.of()));
    }

    /**
     * 获取前N个质检评分最高的工艺参数向量
     */
    @GetMapping("/top/{materialId}")
    public ResponseEntity<List<QualityScoreStatisticsService.MaterialQualityScore>>
    getTopNVectors(@PathVariable String materialId, @RequestParam(defaultValue = "5") int n) {
        return ResponseEntity.ok(scoreService.getTopNQualityVectors(materialId, n));
    }

    /**
     * 获取物料质检汇总
     */
    @GetMapping("/summary")
    public ResponseEntity<List<QualityScoreStatisticsService.MaterialSummary>> getMaterialSummary() {
        return ResponseEntity.ok(scoreService.getMaterialSummary());
    }
}