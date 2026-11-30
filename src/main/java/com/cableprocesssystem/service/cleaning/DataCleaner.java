package com.cableprocesssystem.service.cleaning;

import com.cableprocesssystem.domain.vo.ParameterValue;

//数据清洗接口（责任链节点）
public interface DataCleaner {

    //设置下一个清洗器
    DataCleaner setNext(DataCleaner next);

    //处理清洗
    ParameterValue handle(ParameterValue parameter);

    //执行清洗逻辑
    ParameterValue clean(ParameterValue parameter);
}
