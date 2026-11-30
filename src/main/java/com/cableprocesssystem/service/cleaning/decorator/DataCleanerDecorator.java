package com.cableprocesssystem.service.cleaning.decorator;

import com.cableprocesssystem.domain.vo.ParameterValue;
import com.cableprocesssystem.service.cleaning.DataCleaner;
import lombok.RequiredArgsConstructor;

/**
 * 清洗器装饰器基类
 * 作用：实现装饰器模式，为数据清洗器动态添加功能
 */
@RequiredArgsConstructor
public abstract class DataCleanerDecorator implements DataCleaner {

    /** 被装饰的清洗器对象 */
    protected final DataCleaner wrapped;

    @Override
    public DataCleaner setNext(DataCleaner next) {
        wrapped.setNext(next);
        return this;
    }

    @Override
    public ParameterValue handle(ParameterValue parameter) {
        // 委托给被装饰的清洗器
        return wrapped.handle(parameter);
    }

    @Override
    public ParameterValue clean(ParameterValue parameter) {
        // 委托给被装饰的清洗器
        return wrapped.clean(parameter);
    }
}