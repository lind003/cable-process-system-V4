package com.cableprocesssystem.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cableprocesssystem.domain.entity.RegressionModel;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface RegressionModelRepository extends BaseMapper<RegressionModel> {

@Select("SELECT * FROM regression_models WHERE target_param = #{targetParam} " +
        "AND is_active = 1 ORDER BY r2_score DESC LIMIT 1")
RegressionModel findBestModelByTarget(String targetParam);

@Select("SELECT * FROM regression_models WHERE is_active = 1")
List<RegressionModel> findAllActive();

@Update("UPDATE regression_models SET is_active = 0 WHERE target_param = #{targetParam}")
int deactivateByTarget(String targetParam);
}