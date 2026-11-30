package com.cableprocesssystem.controller;

import com.cableprocesssystem.domain.dto.ProcessReport;
import com.cableprocesssystem.service.facade.DataProcessingFacadeV2;
import com.cableprocesssystem.service.facade.QualityInspectionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/v2")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class DataProcessControllerV2 {

    private final DataProcessingFacadeV2 dataProcessingFacade;
    private final QualityInspectionService qualityInspectionService;

    /**实验二上传新格式excel（带验证和无效记录隔离）**/
    @PostMapping("/process/upload")
    public ResponseEntity<ProcessReport> uploadExcelV2(@RequestParam("file") MultipartFile file) {
        log.info("收到实验二文件上传：{}", file.getOriginalFilename());

            if (file.isEmpty()) {
                return ResponseEntity.badRequest().body(
                        ProcessReport.builder()
                                .failBatches(1)
                                .errorMessages(List.of("文件为空"))
                                .build()
                );
            }

        try {
            // 直接使用 facade 处理，不要重复创建 listener
            ProcessReport report = dataProcessingFacade.processExcelV2(
                    file.getInputStream(),
                    file.getOriginalFilename());

            log.info("处理完成：成功{}，失败{}", report.getSuccessBatches(), report.getFailBatches());
            return ResponseEntity.ok(report);

        } catch (IOException e) {
            log.error("文件读取失败", e);
            return ResponseEntity.internalServerError().body(ProcessReport.builder()
                    .failBatches(1)
                    .errorMessages(List.of("文件读取失败：" + e.getMessage()))
                    .build());
        }
    }



}