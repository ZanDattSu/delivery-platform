package dev.zandattsu.orderservice.redis;

import dev.zandattsu.platform.http.order.OrderDto;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.Map;

@Configuration
@EnableCaching
public class CacheConfig {

    @Bean
    RedisCacheManager cacheManager(
            RedisConnectionFactory connectionFactory,
            JsonMapper jsonMapper
    ) {
        var keySerializer = new StringRedisSerializer();

        var genericJsonSerializer = new GenericJacksonJsonRedisSerializer(jsonMapper);
        var orderDtoSerializer = new JacksonJsonRedisSerializer<>(jsonMapper, OrderDto.class);

        RedisCacheConfiguration defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
                .serializeKeysWith(RedisSerializationContext.SerializationPair.fromSerializer(
                        keySerializer
                ))
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(
                        genericJsonSerializer
                ))
                .entryTtl(Duration.ofMinutes(1));

        RedisCacheConfiguration ordersConfig = RedisCacheConfiguration.defaultCacheConfig()
                .serializeKeysWith(RedisSerializationContext.SerializationPair.fromSerializer(
                        keySerializer
                ))
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(
                        orderDtoSerializer
                ))
                .entryTtl(Duration.ofMinutes(1));

        return RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(defaultConfig)
                .withInitialCacheConfigurations(Map.of(
                        "orders", ordersConfig
                ))
                .transactionAware()
                .build();
    }
}
