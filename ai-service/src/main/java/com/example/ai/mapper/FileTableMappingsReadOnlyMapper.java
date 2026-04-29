package com.example.ai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.file.entity.FileTableMappingEntity;
import com.example.file.mapper.FileTableMappingMapper;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface FileTableMappingsReadOnlyMapper extends BaseMapper<FileTableMappingEntity> {
}
