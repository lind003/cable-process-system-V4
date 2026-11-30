package com.cableprocesssystem.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cableprocesssystem.domain.entity.ProcessParameter;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface ProcessParameterRepository extends BaseMapper<ProcessParameter> {

    @Select("SELECT * FROM process_parameters WHERE batch_id = #{batchId}")
    List<ProcessParameter> findByBatchId(Long batchId);

    @Select("SELECT * FROM process_parameters WHERE batch_id = #{batchId} AND param_code = #{paramCode}")
    ProcessParameter findByBatchIdAndParamCode(@Param("batchId") Long batchId, @Param("paramCode") String paramCode);

    @Select("SELECT COUNT(*) FROM process_parameters WHERE batch_id = #{batchId}")
    int countByBatchId(Long batchId);

    @Delete("DELETE FROM process_parameters WHERE batch_id = #{batchId}")
    int physicalDeleteByBatchId(@Param("batchId") Long batchId);

    /**
     * 获取所有工序参数及其批号信息（用于关联分析）
     */
    @Select("SELECT pp.*, br.batch_no, br.material_id " +
            "FROM process_parameters pp " +
            "INNER JOIN batch_records br ON pp.batch_id = br.batch_id " +
            "WHERE pp.param_code IN ('254', '256', '262', '263', '265', '267', '257', '258')")
    List<Map<String, Object>> findAllProcessParamsWithBatch();

    /**
     * 按物料品号获取工序参数
     */
    @Select("SELECT pp.*, br.batch_no, br.material_id " +
            "FROM process_parameters pp " +
            "INNER JOIN batch_records br ON pp.batch_id = br.batch_id " +
            "WHERE br.material_id = #{materialId} " +
            "AND pp.param_code IN ('254', '256', '262', '263', '265', '267', '257', '258')")
    List<Map<String, Object>> findProcessParamsWithBatchByMaterial(@Param("materialId") String materialId);

    /**
     * 按批号列表查询工序参数
     */
    @Select("<script>" +
            "SELECT pp.*, br.batch_no, br.material_id " +
            "FROM process_parameters pp " +
            "INNER JOIN batch_records br ON pp.batch_id = br.batch_id " +
            "WHERE br.batch_no IN " +
            "<foreach collection='batchNos' item='batchNo' open='(' separator=',' close=')'>" +
            "#{batchNo}" +
            "</foreach>" +
            "AND pp.param_code IN ('254', '256', '262', '263', '265', '267', '257', '258')" +
            "</script>")
    List<Map<String, Object>> findProcessParamsByBatchNos(@Param("batchNos") List<String> batchNos);
}