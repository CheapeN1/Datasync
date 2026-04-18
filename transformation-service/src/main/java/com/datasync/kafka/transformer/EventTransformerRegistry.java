package com.datasync.kafka.transformer;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Tüm EventTransformer implementasyonlarını tablo adına göre indeksler.
 * Yeni bir transformer eklendiğinde bu registry otomatik olarak güncellenir.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EventTransformerRegistry {

    private final List<EventTransformer> transformers;
    private Map<String, EventTransformer> registry;

    @PostConstruct
    void init() {
        registry = transformers.stream()
                .collect(Collectors.toMap(EventTransformer::supportedTable, Function.identity()));
        log.info("[TRANSFORMER-REGISTRY] Kayıtlı transformer'lar: {}", registry.keySet());
    }

    public Optional<EventTransformer> find(String tableName) {
        return Optional.ofNullable(registry.get(tableName));
    }
}
