package com.cableprocesssystem.service.extraction.strategies;

import com.cableprocesssystem.config.ParamMappingConfig;
import com.cableprocesssystem.domain.dto.ExcelRowData;
import com.cableprocesssystem.domain.enums.ParamType;
import com.cableprocesssystem.domain.vo.ParameterValue;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

//护套外径提取策略
@Component
public class SheathDiameterStrategy extends AbstractExtractionStrategy {

    private static final String PROJEXT_CODE = "256";

    public SheathDiameterStrategy(ParamMappingConfig paramMappingConfig) {
        super(paramMappingConfig);
    }

    @Override
    public boolean canExtract(ExcelRowData rowData){
        return PROJEXT_CODE.equals(rowData.getProjectCode());
    }

    @Override
    public ParameterValue extract(ExcelRowData rowData) {
        String raw = rowData.getProjectResult();
        BigDecimal value = parseNumeric(raw);
        return createParameterValue(ParamType.SHEATH_DIAMETER,raw,value);
    }

    @Override
    public String getParamCode(){
        return PROJEXT_CODE;
    }
}
