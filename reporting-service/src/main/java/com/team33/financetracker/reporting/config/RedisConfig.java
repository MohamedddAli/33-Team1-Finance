package com.team33.financetracker.reporting.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

/**
 * Provides the {@code RedisTemplate<String, Object>} bean that
 * {@link com.team33.financetracker.reporting.cache.RedisCacheService}
 * autowires. Spring Boot's default auto-config only registers
 * {@code RedisTemplate<Object, Object>} — the typed string-keyed variant
 * must be declared explicitly, otherwise startup fails with
 * "required a bean of type 'RedisTemplate' that could not be found".
 *
 * <p>{@link ConditionalOnMissingBean} keeps this from clashing if a
 * project-wide template ever lands later.
 */
@Configuration
public class RedisConfig {

    @Bean
    @ConditionalOnMissingBean(name = "redisTemplate")
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);
        template.setKeySerializer(new StringRedisSerializer());
        template.setHashKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(new GenericJackson2JsonRedisSerializer());
        template.setHashValueSerializer(new GenericJackson2JsonRedisSerializer());
        template.afterPropertiesSet();
        return template;
    }
}
