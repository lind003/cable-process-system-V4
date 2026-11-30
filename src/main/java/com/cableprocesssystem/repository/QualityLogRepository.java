package com.cableprocesssystem.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cableprocesssystem.domain.entity.QualityLog;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface QualityLogRepository extends BaseMapper<QualityLog> {
}
