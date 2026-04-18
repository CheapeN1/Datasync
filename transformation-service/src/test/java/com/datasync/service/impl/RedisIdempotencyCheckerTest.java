package com.datasync.service.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RedisIdempotencyCheckerTest {

    @Mock
    private RedisTemplate<String, String> redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private RedisIdempotencyChecker checker;

    @BeforeEach
    void setUp() {
        checker = new RedisIdempotencyChecker(redisTemplate);
    }

    @Test
    void isDuplicate_returnsFalse_whenKeyNotExists() {
        when(redisTemplate.hasKey("idempotency:lsn:99999")).thenReturn(Boolean.FALSE);
        assertThat(checker.isDuplicate(99999L)).isFalse();
    }

    @Test
    void isDuplicate_returnsTrue_whenKeyExists() {
        when(redisTemplate.hasKey("idempotency:lsn:12345")).thenReturn(Boolean.TRUE);
        assertThat(checker.isDuplicate(12345L)).isTrue();
    }

    @Test
    void isDuplicate_returnsFalse_whenLsnIsNull() {
        assertThat(checker.isDuplicate(null)).isFalse();
        verifyNoInteractions(redisTemplate);
    }

    @Test
    void markAsProcessed_setsKeyWithTTL() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        checker.markAsProcessed(12345L);
        verify(valueOperations).set(eq("idempotency:lsn:12345"), eq("1"), any());
    }

    @Test
    void markAsProcessed_doesNothing_whenLsnIsNull() {
        checker.markAsProcessed(null);
        verifyNoInteractions(redisTemplate);
    }
}
