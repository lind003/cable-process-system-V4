package com.cableprocesssystem.service.validation;

import com.cableprocesssystem.domain.entity.QualityLog;
import com.cableprocesssystem.domain.enums.SeverityLevel;
import com.cableprocesssystem.domain.vo.ParameterValue;
import com.cableprocesssystem.repository.QualityLogRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Slf4j
@Service
@RequiredArgsConstructor
public class QualityLogService {

    private final QualityLogRepository qualityLogRepository;
    private final ObjectMapper objectMapper;

    public void logMissingValue(ParameterValue parameter) {
        QualityLog qualityLog = new QualityLog();
        qualityLog.setCheckType("MISSING_VALUE");
        qualityLog.setIssueDesc(String.format("Parameter [%s] is missing", parameter.getParamName()));
        qualityLog.setSeverityLevel(SeverityLevel.WARNING);
        qualityLog.setRawData(toJson(parameter));
        qualityLogRepository.insert(qualityLog);
    }

    public void logOutOfRange(ParameterValue parameter, BigDecimal min, BigDecimal max) {
        QualityLog qualityLog = new QualityLog();
        qualityLog.setCheckType("OUT_OF_RANGE");
        qualityLog.setIssueDesc(String.format("Parameter [%s] value [%s] out of range [%s, %s]",
                parameter.getParamName(), parameter.getNumericValue(), min, max));
        qualityLog.setSeverityLevel(SeverityLevel.ERROR);
        qualityLog.setRawData(toJson(parameter));
        qualityLogRepository.insert(qualityLog);
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            log.error("Failed to convert object to JSON", e);
            return "{}";
        }
    }
}