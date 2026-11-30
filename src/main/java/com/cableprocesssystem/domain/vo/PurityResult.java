package com.cableprocesssystem.domain.vo;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PurityResult {
    private String vectorKey;           // 向量标识
    private ProcessVector vector;         // 向量对象（解析后）
    private Long count;                   // 出现次数
    private double purity;                // 纯度 = count / total
    private long distinctVectors;         // 该分组的不同向量总数
    private long totalRecords;            // 该分组的总记录数
}