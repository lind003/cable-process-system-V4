package com.cableprocesssystem.infrastructure.exception;

import com.cableprocesssystem.domain.dto.ProcessReport;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.util.List;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ProcessReport> handleBusinessException(BusinessException e) {
        log.warn("业务异常: code={}, message={}", e.getErrorCode(), e.getMessage());

        ProcessReport report = ProcessReport.builder()
                .totalRows(0)
                .successBatches(0)
                .failBatches(1)
                .errorMessages(List.of(e.getErrorCode() + ": " + e.getMessage()))
                .processingTimeMs(0)
                .build();

        return ResponseEntity.badRequest().body(report);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ProcessReport> handleMaxUploadSizeException(MaxUploadSizeExceededException e) {
        log.error("文件大小超限", e);

        ProcessReport report = ProcessReport.builder()
                .totalRows(0)
                .successBatches(0)
                .failBatches(1)
                .errorMessages(List.of("文件大小超过限制，最大支持50MB"))
                .processingTimeMs(0)
                .build();

        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).body(report);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProcessReport> handleGenericException(Exception e) {
        log.error("系统异常", e);

        ProcessReport report = ProcessReport.builder()
                .totalRows(0)
                .successBatches(0)
                .failBatches(1)
                .errorMessages(List.of("系统内部错误: " + e.getMessage()))
                .processingTimeMs(0)
                .build();

        return ResponseEntity.internalServerError().body(report);
    }
}