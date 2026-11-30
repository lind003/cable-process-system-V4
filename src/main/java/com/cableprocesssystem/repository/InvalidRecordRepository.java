package com.cableprocesssystem.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cableprocesssystem.domain.entity.InvalidRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import java.util.List;

@Mapper
public interface InvalidRecordRepository extends BaseMapper<InvalidRecord> {

    @Select("SELECT * FROM invalid_records WHERE batch_no = #{batchNo}")
    List<InvalidRecord> findByBatchNo(String batchNo);

    @Select("SELECT * FROM invalid_records WHERE material_id = #{materialId}")
    List<InvalidRecord> findByMaterialId(String materialId);

    @Select("SELECT * FROM invalid_records WHERE operator = #{operator}")
    List<InvalidRecord> findByOperator(String operator);
}