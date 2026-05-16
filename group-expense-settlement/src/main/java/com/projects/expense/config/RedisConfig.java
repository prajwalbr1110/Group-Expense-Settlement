package com.projects.expense.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;

@Configuration
public class RedisConfig {

    /**
     * Using StringRedisTemplate so we can store serialized JSON strings in Redis.
     * ObjectMapper handles serialization/deserialization explicitly in SettlementService,
     * giving us full control over types — avoiding GenericJackson2JsonRedisSerializer
     * type-casting issues with generics like List<SettlementTransaction>.
     */
    @Bean
    public StringRedisTemplate stringRedisTemplate(RedisConnectionFactory connectionFactory) {
        return new StringRedisTemplate(connectionFactory);
    }
}
