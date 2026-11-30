package com.cableprocesssystem.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cableprocesssystem.domain.entity.Material;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface MaterialRepository extends BaseMapper<Material> {

    @Select("SELECT * FROM materials WHERE material_id = #{materialId}")
    Material findByMaterialId(String materialId);


}
