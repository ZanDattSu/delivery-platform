package dev.zandattsu.apigateway.ratelimit;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class RateLimitFilter implements GlobalFilter, Ordered {

    private final FixedWindowRateLimiter fixedWindowRateLimiter;

    @Value("${rate-limit.enabled}")
    private boolean enableRatelimiting;

    @Value("${rate-limit.limit}")
    private Integer rateLimitLimit;

    @Value("${rate-limit.window-size}")
    private Duration windowSize;

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (!enableRatelimiting) {
            return chain.filter(exchange);
        }

        String client = Optional.ofNullable(exchange.getRequest().getHeaders().getFirst("X-API-KEY"))
                .filter(s -> !s.isBlank())
                .orElseGet(() -> Optional.ofNullable(exchange.getRequest().getRemoteAddress())
                        .map(InetSocketAddress::getHostString)
                        .orElse("unknown"));

        return Mono.fromCallable(() -> fixedWindowRateLimiter.allowRequest(client, rateLimitLimit, windowSize))
                .subscribeOn(Schedulers.boundedElastic())
                .flatMap(allowed -> {
                    if (Boolean.TRUE.equals(allowed)) {
                        return chain.filter(exchange);
                    }

                    exchange.getResponse().setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
                    byte[] body = "Rate limit exceeded".getBytes(StandardCharsets.UTF_8);
                    return exchange.getResponse()
                            .writeWith(Mono.just(exchange.getResponse().bufferFactory().wrap(body)));
                });
    }

}
