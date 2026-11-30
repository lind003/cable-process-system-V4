package com.cableprocesssystem.service.extraction;

import com.cableprocesssystem.domain.vo.ParameterBound;

public interface InspectionParameterParser {
    boolean canParse(String paramValue);
    ParameterBound parse(String paramValue);
}