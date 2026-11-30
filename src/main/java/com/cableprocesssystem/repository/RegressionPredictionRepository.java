package com.cableprocesssystem.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cableprocesssystem.domain.entity.RegressionPrediction;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface RegressionPredictionRepository extends BaseMapper<RegressionPrediction> {

@Select("SELECT * FROM regression_predictions WHERE model_id = #{modelId}")
List<RegressionPrediction> findByModelId(Long modelId);

@Select("SELECT * FROM regression_predictions WHERE batch_no = #{batchNo}")
List<RegressionPrediction> findByBatchNo(String batchNo);
}