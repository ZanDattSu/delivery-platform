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
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.Map;

@Configuration
@EnableCaching
public class CacheConfig {

    public static final Duration ORDERS_CACHE_TTL = Duration.ofMinutes(1);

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
                .entryTtl(ORDERS_CACHE_TTL);

        RedisCacheConfiguration ordersConfig = RedisCacheConfiguration.defaultCacheConfig()
                .serializeKeysWith(RedisSerializationContext.SerializationPair.fromSerializer(
                        keySerializer
                ))
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(
                        orderDtoSerializer
                ))
                .entryTtl(ORDERS_CACHE_TTL);

        return RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(defaultConfig)
                .withInitialCacheConfigurations(Map.of(
                        "orders", ordersConfig
                ))
                .transactionAware()
                .build();
    }

    @Bean
    RedisTemplate<String, OrderDto> orderRedisTemplate(
            RedisConnectionFactory connectionFactory,
            JsonMapper jsonMapper
    ) {
        var keySerializer = new StringRedisSerializer();
        var valueSerializer = new JacksonJsonRedisSerializer<>(jsonMapper, OrderDto.class);

        var redisTemplate = new RedisTemplate<String, OrderDto>();
        redisTemplate.setConnectionFactory(connectionFactory);
        redisTemplate.setKeySerializer(keySerializer);
        redisTemplate.setValueSerializer(valueSerializer);
        redisTemplate.setHashKeySerializer(keySerializer);
        redisTemplate.setHashValueSerializer(valueSerializer);
        redisTemplate.afterPropertiesSet();
        return redisTemplate;
    }
}
