package dev.zandattsu.orderservice.service;

import dev.zandattsu.orderservice.domain.OrderMapper;
import dev.zandattsu.orderservice.entity.Order;
import dev.zandattsu.orderservice.redis.CacheConfig;
import dev.zandattsu.platform.http.order.OrderDto;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class CachedOrderFacade {

    private static final String ORDERS_CACHE_KEY_PREFIX = "orders:";

    private final OrderQueryService orderQueryService;
    private final OrderMapper orderMapper;
    private final RedisTemplate<String, OrderDto> orderRedisTemplate;
    private final OrderMetrics orderMetrics;

    public OrderDto getOrderById(UUID orderId) {
        String cacheKey = cacheKey(orderId);
        long cacheReadStartedAt = System.nanoTime();
        orderMetrics.recordCacheReadStarted();

        try {
            OrderDto cached = orderRedisTemplate.opsForValue().get(cacheKey);
            if (cached != null) {
                orderMetrics.recordCacheReadHit(durationSince(cacheReadStartedAt));
                return cached;
            }
            orderMetrics.recordCacheReadMiss(durationSince(cacheReadStartedAt));
        } catch (RuntimeException ex) {
            orderMetrics.recordCacheReadError(durationSince(cacheReadStartedAt));
            log.warn("Failed to read order from cache: orderId={}", orderId, ex);
        }

        Order order = orderQueryService.getOrderById(orderId);
        OrderDto dto = orderMapper.toOrderDto(order);

        putInCache(orderId, dto);
        return dto;
    }

    public void putOrder(Order order) {
        OrderDto dto = orderMapper.toOrderDto(order);
        putInCache(order.getId(), dto);
    }

    private void putInCache(UUID orderId, OrderDto dto) {
        String cacheKey = cacheKey(orderId);
        long cacheWriteStartedAt = System.nanoTime();
        orderMetrics.recordCacheWriteStarted();
        try {
            orderRedisTemplate.opsForValue().set(cacheKey, dto, CacheConfig.ORDERS_CACHE_TTL);
            orderMetrics.recordCacheWriteSuccess(durationSince(cacheWriteStartedAt));
        } catch (RuntimeException ex) {
            orderMetrics.recordCacheWriteError(durationSince(cacheWriteStartedAt));
            log.warn("Failed to write order to cache: orderId={}", orderId, ex);
        }
    }

    private Duration durationSince(long startedAtNanos) {
        return Duration.ofNanos(System.nanoTime() - startedAtNanos);
    }

    private String cacheKey(UUID orderId) {
        return ORDERS_CACHE_KEY_PREFIX + orderId;
    }
}
