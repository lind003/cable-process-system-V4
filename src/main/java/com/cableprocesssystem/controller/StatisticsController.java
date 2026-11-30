package com.cableprocesssystem.controller;

import com.cableprocesssystem.domain.entity.BatchRecord;
import com.cableprocesssystem.domain.entity.Material;
import com.cableprocesssystem.domain.vo.PurityResult;
import com.cableprocesssystem.repository.BatchRecordRepository;
import com.cableprocesssystem.repository.MaterialRepository;
import com.cableprocesssystem.service.statistics.AdvancedStatisticsService;
import com.cableprocesssystem.service.statistics.StatisticsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class StatisticsController {

    private final AdvancedStatisticsService statisticsService;
    private final MaterialRepository materialRepository;
    private final BatchRecordRepository batchRecordRepository;

    /**
     * 物料品号纯度统计
     */
    @GetMapping("/statistics/material/{materialId}/purity")
    public ResponseEntity<List<PurityResult>> getMaterialStatistics(@PathVariable String materialId) {
        log.info("物料品号纯度统计: {}", materialId);
        return ResponseEntity.ok(statisticsService.getMaterialVectorPurity(materialId));
    }

    /**
     * 获取所有物料品号纯度
     */
    @GetMapping("/statistics/materials/purity")
    public ResponseEntity<Map<String,List<PurityResult>>> getAllMaterialStatistics() {
        log.info("查询所有物料品号纯度");
        return ResponseEntity.ok(statisticsService.getAllMaterialVectorPurity());
    }

    /**
     * 生产次数统计
     */
    @GetMapping("/statistics/material/{materialId}/production-count")
    public ResponseEntity<Long> getProductionCount(@PathVariable String materialId){
        return ResponseEntity.ok(statisticsService.getProductionCountByMaterial(materialId));
    }
    @GetMapping("production-counts")
    public ResponseEntity<Map<String, Long>> getProductionCounts() {
        return ResponseEntity.ok(statisticsService.getAllProductionCounts());
    }

    /**向量生产次数**/
    @GetMapping("/statistics/material/{materialId}/vector-counts")
    public ResponseEntity<List<AdvancedStatisticsService.VectorProductionCount>> getVectorCount(@PathVariable String materialId){
        return ResponseEntity.ok(statisticsService.getVectorProductionCounts(materialId));
    }

    // ========== 实验四删除的API（操机手纯度统计） ==========
    // 以下两个API已删除：
    // GET /statistics/operator/{operator}/purity
    // GET /statistics/operators/purity

    /**
     * 获取所有物料列表
     */
    @GetMapping("/statistics/materials")
    public ResponseEntity<List<Material>> getMaterialList() {
        log.info("查询所有物料列表");
        List<Material> materials = materialRepository.selectList(null);
        return ResponseEntity.ok(materials);
    }

    /**
     * 获取所有批次列表
     */
    @GetMapping("/statistics/batches")
    public ResponseEntity<List<BatchRecord>> getBatchList() {
        log.info("查询所有批次列表");
        List<BatchRecord> batches = batchRecordRepository.selectList(null);
        return ResponseEntity.ok(batches);
    }
    // ========== 兼容浏览器自动请求（不带 /statistics）==========

    @GetMapping("/materials")
    public ResponseEntity<List<Material>> getMaterialsDirect() {
        log.info("处理 /api/materials 请求");
        List<Material> materials = materialRepository.selectList(null);
        return ResponseEntity.ok(materials);
    }

    @GetMapping("/batches")
    public ResponseEntity<List<BatchRecord>> getBatchesDirect() {
        log.info("处理 /api/batches 请求");
        List<BatchRecord> batches = batchRecordRepository.selectList(null);
        return ResponseEntity.ok(batches);
    }
}