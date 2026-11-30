package com.cableprocesssystem.domain.dto;

import lombok.Builder;
import lombok.Data;
import java.util.List;

//处理报告DTO
@Data
@Builder
public class ProcessReport {
    private int totalRows;
    private int successBatches;
    private int failBatches;
    private List<String> errorMessages;
    private long processingTimeMs;


}
