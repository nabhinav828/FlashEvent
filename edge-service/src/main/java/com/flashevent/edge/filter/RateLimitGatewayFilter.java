package com.flashevent.edge.filter;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.function.Supplier;

/**
 * Rate limit by client IP using Bucket4j. Returns 429 when limit exceeded.
 * Mitigates DDoS and simple bot scalping.
 */
@Component
public class RateLimitGatewayFilter implements GlobalFilter, Ordered {

    private final Map<String, Bucket> bucketCache;
    private final Bandwidth defaultBandwidth;

    public RateLimitGatewayFilter(Map<String, Bucket> bucketCache, Bandwidth defaultBandwidth) {
        this.bucketCache = bucketCache;
        this.defaultBandwidth = defaultBandwidth;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String key = resolveKey(exchange.getRequest());
        Bucket bucket = bucketCache.computeIfAbsent(key, k -> Bucket.builder().addLimit(defaultBandwidth).build());
        if (bucket.tryConsume(1)) {
            return chain.filter(exchange);
        }
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
        return response.setComplete();
    }

    private String resolveKey(ServerHttpRequest request) {
        String forwarded = request.getHeaders().getFirst("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        if (request.getRemoteAddress() != null) {
            return request.getRemoteAddress().getAddress().getHostAddress();
        }
        return "unknown";
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
