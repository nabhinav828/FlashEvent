package com.flashevent.edge.config;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bucket4j in-memory buckets per key (e.g. IP). Mitigates DDoS and bot scalping.
 * For multi-node, use Redis-backed Bucket4j.
 */
@Configuration
public class RateLimitConfig {

    @Value("${rate-limit.capacity:100}")
    private int capacity;

    @Value("${rate-limit.refill-minutes:1}")
    private int refillMinutes;

    @Bean
    public Map<String, Bucket> bucketCache() {
        return new ConcurrentHashMap<>();
    }

    @Bean
    public Bandwidth defaultBandwidth() {
        return Bandwidth.classic(capacity, Refill.greedy(capacity, Duration.ofMinutes(refillMinutes)));
    }
}
