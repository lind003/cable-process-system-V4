package com.cableprocesssystem.infrastructure.exception;

import lombok.Getter;

@Getter
public class BusinessException extends RuntimeException {

    private final String errorCode;
    private final Object data;

    public BusinessException(String message) {
        super(message);
        this.errorCode = "BUSINESS_ERROR";
        this.data = null;
    }

    public BusinessException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
        this.data = null;
    }

    public BusinessException(String message, Throwable cause) {
        super(message, cause);
        this.errorCode = "BUSINESS_ERROR";
        this.data = null;
    }

    public BusinessException(String errorCode, String message, Object data) {
        super(message);
        this.errorCode = errorCode;
        this.data = data;
    }

    // 常用预定义异常
    public static BusinessException fileEmpty() {
        return new BusinessException("FILE_EMPTY", "文件为空");
    }

    public static BusinessException fileParseFailed(String fileName, Throwable cause) {
        return new BusinessException("FILE_PARSE_ERROR",
                String.format("文件[%s]解析失败", fileName), cause);
    }

    public static BusinessException batchNotFound(String batchNo) {
        return new BusinessException("BATCH_NOT_FOUND",
                String.format("批次[%s]不存在", batchNo));
    }

    public static BusinessException duplicateBatch(String batchNo) {
        return new BusinessException("DUPLICATE_BATCH",
                String.format("批次[%s]已存在", batchNo));
    }

    public static BusinessException missingParameters(String batchNo, java.util.List<String> missingParams) {
        return new BusinessException("MISSING_PARAMETERS",
                String.format("批次[%s]缺少参数: %s", batchNo, missingParams));
    }
}