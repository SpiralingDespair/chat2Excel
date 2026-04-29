package com.example.gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.ReactiveRedisConnectionFactory;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

/**
 * redis配置类
 */
@Configuration
public class RedisConfig {
    /**
     * 构建ReactiveRedisTemplate
     * @param connectionFactory 连接工厂
     * @return 示例对象
     */
    @Bean
    public ReactiveRedisTemplate<String,String> reactiveRedisTemplate(ReactiveRedisConnectionFactory connectionFactory) {
        //1.序列化
        StringRedisSerializer serializer = new StringRedisSerializer();
        //创建builder
        RedisSerializationContext.RedisSerializationContextBuilder<String,String> builder = RedisSerializationContext.newSerializationContext();

        RedisSerializationContext<String,String> context = builder
                .key(serializer)
                .value(serializer)
                .hashKey(serializer)
                .hashValue(serializer).build();
        return new ReactiveRedisTemplate<>(connectionFactory, context);
    }
}
