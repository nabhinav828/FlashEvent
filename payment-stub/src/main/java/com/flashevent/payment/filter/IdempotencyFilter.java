package com.flashevent.payment.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

/**
 * Idempotency-Key filter: same transactionId is never charged twice.
 * Stores result in Redis with TTL (e.g. 24h).
 */
@Component
public class IdempotencyFilter extends OncePerRequestFilter {

    private static final String IDEMPOTENCY_HEADER = "Idempotency-Key";
    private static final String REDIS_PREFIX = "idempotency:";

    private final StringRedisTemplate redisTemplate;
    private final long ttlHours;

    public IdempotencyFilter(StringRedisTemplate redisTemplate,
                              @Value("${payment.idempotency.ttl-hours:24}") long ttlHours) {
        this.redisTemplate = redisTemplate;
        this.ttlHours = ttlHours;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        if (!"POST".equalsIgnoreCase(request.getMethod()) || !request.getRequestURI().contains("/pay")) {
            filterChain.doFilter(request, response);
            return;
        }
        String key = request.getHeader(IDEMPOTENCY_HEADER);
        if (key == null || key.isBlank()) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write("{\"error\":\"Missing Idempotency-Key header\"}");
            return;
        }
        String redisKey = REDIS_PREFIX + key;
        String cached = redisTemplate.opsForValue().get(redisKey);
        if (cached != null) {
            response.setStatus(HttpServletResponse.SC_OK);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write(cached);
            return;
        }
        ContentCachingResponseWrapper responseWrapper = new ContentCachingResponseWrapper(response);
        try {
            filterChain.doFilter(request, responseWrapper);
            byte[] content = responseWrapper.getContentAsByteArray();
            if (content.length > 0) {
                redisTemplate.opsForValue().set(redisKey, new String(content), ttlHours, TimeUnit.HOURS);
            }
        } finally {
            responseWrapper.copyBodyToResponse();
        }
    }
}
