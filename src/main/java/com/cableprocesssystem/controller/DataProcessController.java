package com.cableprocesssystem.controller;

import com.cableprocesssystem.domain.dto.ProcessReport;
import com.cableprocesssystem.infrastructure.excel.ExcelDataListener;
import com.cableprocesssystem.infrastructure.excel.ExcelRowConverter;
import com.cableprocesssystem.service.facade.DataProcessingFacade;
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
@RequestMapping("/api/process")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class DataProcessController {

    private final DataProcessingFacade dataProcessingFacade;

    @PostMapping
    public ResponseEntity<ProcessReport> uploadExcel(@RequestParam("file") MultipartFile file) {
        log.info("收到文件上传请求：{}", file.getOriginalFilename());

        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(ProcessReport.builder()
                    .failBatches(1)
                    .errorMessages(List.of("文件为空"))
                    .build());
        }

        try {
            // 直接使用 facade 处理，不要重复创建 listener
            ProcessReport report = dataProcessingFacade.processExcel(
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