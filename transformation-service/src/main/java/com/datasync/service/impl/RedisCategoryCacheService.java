package com.datasync.service.impl;

import com.datasync.model.entity.Category;
import com.datasync.repository.jpa.CategoryRepository;
import com.datasync.service.CategoryCacheService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;

/**
 * Kategori adlarını Redis'te cache'ler.
 * Redis Hash: "category:names" → {categoryId: categoryName}
 * Cache miss durumunda PostgreSQL'den çeker ve cache'e yazar.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RedisCategoryCacheService implements CategoryCacheService {

    private static final String CACHE_KEY = "category:names";
    private static final Duration CACHE_TTL = Duration.ofHours(6);

    private final RedisTemplate<String, String> redisTemplate;
    private final CategoryRepository categoryRepository;

    @Override
    public Optional<String> getCategoryName(Long categoryId) {
        if (categoryId == null) return Optional.empty();

        String cached = (String) redisTemplate.opsForHash().get(CACHE_KEY, categoryId.toString());
        if (cached != null) {
            return Optional.of(cached);
        }

        return categoryRepository.findById(categoryId)
                .map(Category::getName)
                .map(name -> {
                    redisTemplate.opsForHash().put(CACHE_KEY, categoryId.toString(), name);
                    log.debug("[CACHE] categoryId={} DB'den okundu ve cache'lendi.", categoryId);
                    return name;
                });
    }

    @Override
    public void evict(Long categoryId) {
        if (categoryId == null) return;
        redisTemplate.opsForHash().delete(CACHE_KEY, categoryId.toString());
        log.debug("[CACHE] categoryId={} cache'den silindi.", categoryId);
    }
}
