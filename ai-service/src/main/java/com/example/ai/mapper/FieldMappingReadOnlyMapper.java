package com.example.ai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.file.entity.FieldMappingEntity;
import com.example.file.mapper.FieldMappingMapper;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface FieldMappingReadOnlyMapper extends BaseMapper<FieldMappingEntity> {
}
