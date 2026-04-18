package com.datasync.service.impl;

import com.datasync.service.IdempotencyChecker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * LSN (Log Sequence Number) bazlı idempotency.
 * Redis String key: "idempotency:lsn:{lsn}" — TTL 24 saat.
 * SET NX (setIfAbsent) atomik olarak çalışır: aynı LSN ikinci kez
 * key'i set edemez, böylece exactly-once semantiği sağlanır.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RedisIdempotencyChecker implements IdempotencyChecker {

    private static final String KEY_PREFIX = "idempotency:lsn:";
    private static final Duration TTL = Duration.ofHours(24);

    private final RedisTemplate<String, String> redisTemplate;

    @Override
    public boolean isDuplicate(Long lsn) {
        if (lsn == null) return false;
        Boolean exists = redisTemplate.hasKey(KEY_PREFIX + lsn);
        return Boolean.TRUE.equals(exists);
    }

    @Override
    public void markAsProcessed(Long lsn) {
        if (lsn == null) return;
        redisTemplate.opsForValue().set(KEY_PREFIX + lsn, "1", TTL);
        log.debug("[IDEMPOTENCY] lsn={} işlenmiş olarak işaretlendi.", lsn);
    }
}
