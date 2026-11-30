package com.cableprocesssystem.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cableprocesssystem.domain.entity.CorrelationAnalysis;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface CorrelationAnalysisRepository extends BaseMapper<CorrelationAnalysis> {

@Select("SELECT * FROM correlation_analysis WHERE analysis_type = 'ALL' " +
        "ORDER BY ABS(pearson_coefficient) DESC")
List<CorrelationAnalysis> findAllOrderByStrength();

@Select("SELECT * FROM correlation_analysis WHERE process_param = #{processParam} " +
        "AND analysis_type = 'ALL'")
List<CorrelationAnalysis> findByProcessParam(@Param("processParam") String processParam);

@Select("SELECT * FROM correlation_analysis WHERE quality_param = #{qualityParam} " +
        "AND analysis_type = 'ALL'")
List<CorrelationAnalysis> findByQualityParam(@Param("qualityParam") String qualityParam);

@Insert("INSERT INTO correlation_analysis " +
        "(material_id, process_param, quality_param, pearson_coefficient, p_value, " +
        "sample_count, correlation_strength, analysis_type) " +
        "VALUES (#{materialId}, #{processParam}, #{qualityParam}, #{pearsonCoefficient}, " +
        "#{pValue}, #{sampleCount}, #{correlationStrength}, #{analysisType}) " +
        "ON DUPLICATE KEY UPDATE " +
        "pearson_coefficient = #{pearsonCoefficient}, " +
        "p_value = #{pValue}, " +
        "sample_count = #{sampleCount}, " +
        "correlation_strength = #{correlationStrength}, " +
        "create_time = NOW()")
int upsert(CorrelationAnalysis analysis);
}