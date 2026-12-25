package com.coradio.notification.infrastructure.in.redis;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;
import java.util.List;

@Configuration
@RequiredArgsConstructor
@Slf4j
@EnableConfigurationProperties(RedisStreamProperties.class)
public class RedisStreamConfig {

    private final RedisStreamProperties properties;

    @Bean
    RedisStreamInitializer redisStreamInitializer(
            StringRedisTemplate redisTemplate,
            RedisStreamListener listener,
            List<RedisStreamHandler> handlers
    ) {
        return new RedisStreamInitializer(
                redisTemplate,
                properties,
                listener,
                handlers
        );
    }
}
