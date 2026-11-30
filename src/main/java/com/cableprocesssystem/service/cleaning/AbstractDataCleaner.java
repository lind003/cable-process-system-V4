package com.cableprocesssystem.service.cleaning;

import com.cableprocesssystem.domain.vo.ParameterValue;
import lombok.extern.slf4j.Slf4j;

//抽象清洗器（实现链式调用
@Slf4j
public abstract class AbstractDataCleaner implements DataCleaner{

    protected DataCleaner next;

    @Override
    public DataCleaner setNext(DataCleaner next) {
        this.next = next;
        return next;
    }

    @Override
    public ParameterValue handle(ParameterValue parameter) {
        ParameterValue cleaned = clean(parameter);
        if(next != null){
            cleaned = next.handle(cleaned);
        }
        return cleaned;
    }
}
