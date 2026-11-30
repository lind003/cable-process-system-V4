package com.cableprocesssystem.service.extraction;

import com.cableprocesssystem.domain.dto.ExcelRowData;
import com.cableprocesssystem.domain.enums.ParamType;
import com.cableprocesssystem.domain.vo.ParameterValue;
import com.cableprocesssystem.config.ParamMappingConfig;
import com.cableprocesssystem.service.extraction.strategies.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.List;

//提取上下文
@Slf4j
@Component
@RequiredArgsConstructor
public class ExtractionContext {
    private final List<ExtractionStrategy> strategies = new ArrayList<>();
    private final ParamMappingConfig paramMappingConfig;

    // 通过构造函数注入所有策略
    private final CableDiameterStrategy cableDiameterStrategy;
    private final SheathDiameterStrategy sheathDiameterStrategy;
    private final ExtrusionInnerDieStrategy extrusionInnerDieStrategy;
    private final ExtrusionOuterDieStrategy extrusionOuterDieStrategy;
    private final ScrewSpeedStrategy screwSpeedStrategy;
    private final ScrewCurrentStrategy screwCurrentStrategy;
    private final ProduceSpeedStrategy produceSpeedStrategy;
    private final ActualSpeedStrategy actualSpeedStrategy;

    @PostConstruct
    public void init(){
        //注册所有策略
        strategies.add(cableDiameterStrategy);
        strategies.add(sheathDiameterStrategy);
        strategies.add(extrusionInnerDieStrategy);
        strategies.add(extrusionOuterDieStrategy);
        strategies.add(screwSpeedStrategy);
        strategies.add(screwCurrentStrategy);
        strategies.add(produceSpeedStrategy);
        strategies.add(actualSpeedStrategy);

        log.info("已注册 {} 个提取策略",strategies.size());
    }

    //提取参数
    public ParameterValue extractParameter(ExcelRowData rowData) {
        for (ExtractionStrategy strategy : strategies) {
            if (strategy.canExtract(rowData)) {
                return strategy.extract(rowData);
            }
        }
        return null;
    }

    //获取所有策略
    public List<ExtractionStrategy> getAllStrategies() {
        return new ArrayList<>(strategies);
    }

}
