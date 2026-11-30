package com.cableprocesssystem.service.extraction.strategies;

import com.cableprocesssystem.config.ParamMappingConfig;
import com.cableprocesssystem.domain.dto.ExcelRowData;
import com.cableprocesssystem.domain.enums.ParamType;
import com.cableprocesssystem.domain.vo.ParameterValue;
import org.apache.xmlbeans.impl.xb.xsdschema.Public;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

//挤出内膜提取策略
@Component
public class ExtrusionInnerDieStrategy extends AbstractExtractionStrategy{

    private static final String PROJECT_CODE = "262";

    public ExtrusionInnerDieStrategy(ParamMappingConfig paramMappingConfig) {
        super(paramMappingConfig);
    }

    @Override
    public boolean canExtract(ExcelRowData rowData){
        return PROJECT_CODE.equals(rowData.getProjectCode());
    }

    @Override
    public ParameterValue extract(ExcelRowData rowData){
        String raw =rowData.getProjectResult();
        BigDecimal value = parseNumeric(raw);
        return createParameterValue(ParamType.EXTRUSION_INNER_DIE,raw,value);
    }

    @Override
    public String getParamCode(){
        return PROJECT_CODE;
    }
}
