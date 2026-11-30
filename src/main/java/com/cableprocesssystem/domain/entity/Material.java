package com.cableprocesssystem.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

//物料品号实体
@Data
@TableName("materials")
public class Material {

    @TableId(type = IdType.INPUT)
    private String materialId;

    private String materialName;

    private String specModel;

    private Integer fiberCount;

    private String unit;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime updateTime;

    @TableLogic
    @TableField(select = false)
    private Integer deleted;
}
