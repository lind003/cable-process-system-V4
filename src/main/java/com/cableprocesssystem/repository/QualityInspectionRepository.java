package com.cableprocesssystem.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cableprocesssystem.domain.entity.QualityInspection;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface QualityInspectionRepository extends BaseMapper<QualityInspection> {

    @Select("SELECT * FROM quality_inspections WHERE batch_no = #{batchNo}")
    List<QualityInspection> findByBatchNo(String batchNo);

    @Select("SELECT * FROM quality_inspections WHERE material_id = #{materialId}")
    List<QualityInspection> findByMaterialId(String materialId);

    @Select("SELECT DISTINCT batch_no FROM quality_inspections WHERE is_ok = false")
    List<String> findFailedBatchNos();

    // ==================== 实验四新增查询 ====================

    /**
     * 获取所有定量品质检验数据
     */
    @Select("SELECT batch_no, check_item, inspection_value " +
            "FROM quality_inspections " +
            "WHERE is_quantitative = 1 " +
            "AND inspection_value IS NOT NULL " +
            "AND inspection_value REGEXP '^[0-9]+\\\\.?[0-9]*$'")
    List<Map<String, Object>> findAllQuantitative();

    /**
     * 按物料品号获取定量品质检验数据
     */
    @Select("SELECT batch_no, check_item, inspection_value " +
            "FROM quality_inspections " +
            "WHERE is_quantitative = 1 " +
            "AND material_id = #{materialId} " +
            "AND inspection_value IS NOT NULL " +
            "AND inspection_value REGEXP '^[0-9]+\\\\.?[0-9]*$'")
    List<Map<String, Object>> findQuantitativeByMaterial(@Param("materialId") String materialId);

    /**
     * 按检查项目获取品质检验数据
     */
    @Select("SELECT batch_no, check_item, inspection_value " +
            "FROM quality_inspections " +
            "WHERE check_item = #{checkItem} " +
            "AND inspection_value IS NOT NULL")
    List<Map<String, Object>> findByCheckItem(@Param("checkItem") String checkItem);

    /**
     * 获取所有定量检查项目及其出现次数
     */
    @Select("SELECT check_item, COUNT(*) as count " +
            "FROM quality_inspections " +
            "WHERE is_quantitative = 1 " +
            "GROUP BY check_item " +
            "ORDER BY count DESC")
    List<Map<String, Object>> findQuantitativeCheckItems();

    /**
     * 按批号列表查询工序参数（关联查询）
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