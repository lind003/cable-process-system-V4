package com.cableprocesssystem.repository;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cableprocesssystem.domain.entity.BatchRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.util.List;

@Mapper
public interface BatchRecordRepository extends BaseMapper<BatchRecord> {

    @Select("SELECT * FROM batch_records WHERE batch_no = #{batchNo}")
    BatchRecord findByBatchNo(String batchNo);

    @Select("SELECT * FROM batch_records WHERE material_id = #{materialId}")
    List<BatchRecord> findByMaterialId(String materialId);

    @Select("SELECT COUNT(*) FROM batch_records WHERE batch_no = #{batchNo}")
    boolean existsByBatchNo(String batchNo);
}
