
package com.brewops.backend.security;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.stereotype.Service;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;

@Service
public class LoginRateLimitService {

    private static final int MAX_ATTEMPTS = 5;

    private static final long BUCKET_EXPIRY_MILLIS =
            Duration.ofMinutes(30).toMillis();

    private static final int CLEANUP_INTERVAL = 100;

    private final ConcurrentMap<String, BucketEntry> buckets =
            new ConcurrentHashMap<>();

    private final AtomicLong operationCounter = new AtomicLong();

    private static class BucketEntry {

        private final Bucket bucket;
        private volatile long lastAccessTime;

        private BucketEntry(Bucket bucket) {
            this.bucket = bucket;
            this.lastAccessTime = System.currentTimeMillis();
        }

        private void updateAccessTime() {
            this.lastAccessTime = System.currentTimeMillis();
        }
    }

    private Bucket createBucket() {

        Bandwidth limit = Bandwidth.builder()
                .capacity(MAX_ATTEMPTS)
                .refillIntervally(5, Duration.ofMinutes(15))
                .build();

        return Bucket.builder()
                .addLimit(limit)
                .build();
    }

    private BucketEntry getBucketEntry(String key) {

        BucketEntry entry = buckets.computeIfAbsent(
                key,
                ignored -> new BucketEntry(createBucket())
        );

        entry.updateAccessTime();

        performCleanupIfRequired();

        return entry;
    }

    // Check whether login attempts are allowed
    public boolean isAllowed(String key) {

        BucketEntry entry = getBucketEntry(key);

        return entry.bucket.getAvailableTokens() > 0;
    }

    // Record only failed login attempts
    public void recordFailure(String key) {

        BucketEntry entry = getBucketEntry(key);

        entry.bucket.tryConsume(1);
    }

    // Reset the bucket after successful login
    public void reset(String key) {

        buckets.remove(key);
    }

    // Remove inactive buckets periodically during requests
    private void performCleanupIfRequired() {

        long count = operationCounter.incrementAndGet();

        if (count % CLEANUP_INTERVAL != 0) {
            return;
        }

        long currentTime = System.currentTimeMillis();

        buckets.entrySet().removeIf(entry ->
                currentTime - entry.getValue().lastAccessTime
                        > BUCKET_EXPIRY_MILLIS
        );
    }
}
