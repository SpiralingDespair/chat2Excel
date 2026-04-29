package com.example.ai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.ai.entity.AiRequestEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI请求记录MAPPER
 */
@Mapper
public interface AiRequestMapper extends BaseMapper<AiRequestEntity> {
}