package com.example.productapi.config;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory rate limiter using Bucket4j token-bucket algorithm.
 * Each unique key (IP or username) gets its own bucket.
 *
 * For production with Redis-backed distributed rate limiting,
 * replace the local map with Bucket4j's RedisProxyManager.
 */
@Configuration
public class RateLimitConfig {

    @Value("${app.rate-limit.capacity}")
    private long capacity;

    @Value("${app.rate-limit.refill-tokens}")
    private long refillTokens;

    @Value("${app.rate-limit.refill-duration-seconds}")
    private long refillDurationSeconds;

    // Per-key bucket registry
    private final Map<String, Bucket> bucketCache = new ConcurrentHashMap<>();

    public Bucket resolveBucket(String key) {
        return bucketCache.computeIfAbsent(key, this::newBucket);
    }

    private Bucket newBucket(String key) {
        Bandwidth limit = Bandwidth.classic(
                capacity,
                Refill.greedy(refillTokens, Duration.ofSeconds(refillDurationSeconds))
        );
        return Bucket.builder().addLimit(limit).build();
    }
}