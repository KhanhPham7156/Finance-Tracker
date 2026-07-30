package com.khanhpham.financetracker.service;

import com.khanhpham.financetracker.config.RateLimitConfig;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RateLimiterService {

    public enum RateLimitType {
        LOGIN,
        REGISTER,
        AUTH,
        API,
        ADMIN
    }

    public record RateLimitResult(
            boolean consumed,
            long remainingTokens,
            long nanosToWaitForRefill,
            long capacity
    ) {
        public long getSecondsToWaitForRefill() {
            if (nanosToWaitForRefill <= 0) {
                return 0;
            }
            return (nanosToWaitForRefill / 1_000_000_000L) + 1;
        }
    }

    private final RateLimitConfig rateLimitConfig;
    private final Map<String, Bucket> loginBuckets = new ConcurrentHashMap<>();
    private final Map<String, Bucket> registerBuckets = new ConcurrentHashMap<>();
    private final Map<String, Bucket> authBuckets = new ConcurrentHashMap<>();
    private final Map<String, Bucket> apiBuckets = new ConcurrentHashMap<>();
    private final Map<String, Bucket> adminBuckets = new ConcurrentHashMap<>();

    public RateLimiterService(RateLimitConfig rateLimitConfig) {
        this.rateLimitConfig = rateLimitConfig;
    }

    public boolean isEnabled() {
        return rateLimitConfig.isEnabled();
    }

    public RateLimitResult tryConsume(String key, RateLimitType type) {
        RateLimitConfig.LimitProperties limitProps = switch (type) {
            case LOGIN -> rateLimitConfig.getLogin();
            case REGISTER -> rateLimitConfig.getRegister();
            case AUTH -> rateLimitConfig.getAuth();
            case ADMIN -> rateLimitConfig.getAdmin();
            case API -> rateLimitConfig.getApi();
        };

        Map<String, Bucket> bucketMap = switch (type) {
            case LOGIN -> loginBuckets;
            case REGISTER -> registerBuckets;
            case AUTH -> authBuckets;
            case ADMIN -> adminBuckets;
            case API -> apiBuckets;
        };

        Bucket bucket = bucketMap.computeIfAbsent(key, k -> createNewBucket(limitProps));
        ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);

        return new RateLimitResult(
                probe.isConsumed(),
                probe.getRemainingTokens(),
                probe.getNanosToWaitForRefill(),
                limitProps.getCapacity()
        );
    }

    private Bucket createNewBucket(RateLimitConfig.LimitProperties limitProps) {
        Bandwidth limit = Bandwidth.builder()
                .capacity(limitProps.getCapacity())
                .refillGreedy(limitProps.getCapacity(), Duration.ofSeconds(limitProps.getDurationSeconds()))
                .build();

        return Bucket.builder()
                .addLimit(limit)
                .build();
    }

    public void clearBuckets() {
        loginBuckets.clear();
        registerBuckets.clear();
        authBuckets.clear();
        apiBuckets.clear();
        adminBuckets.clear();
    }
}
