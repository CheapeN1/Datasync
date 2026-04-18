package com.datasync.service;

import java.util.Optional;

public interface CategoryCacheService {

    Optional<String> getCategoryName(Long categoryId);

    void evict(Long categoryId);
}
