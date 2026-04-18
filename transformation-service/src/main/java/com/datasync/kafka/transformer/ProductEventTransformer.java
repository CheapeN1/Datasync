package com.datasync.kafka.transformer;

import com.datasync.model.event.DebeziumProductEvent;
import com.datasync.model.event.EnrichedProductEvent;
import com.datasync.model.event.ProductPayload;
import com.datasync.service.CategoryCacheService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Strategy Pattern implementasyonu — "products" tablosu için.
 * Yeni bir tablo geldiğinde bu sınıfa dokunulmaz; yeni bir EventTransformer yazılır.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProductEventTransformer implements EventTransformer {

    private final CategoryCacheService categoryCacheService;

    @Override
    public String supportedTable() {
        return "products";
    }

    @Override
    public EnrichedProductEvent transform(DebeziumProductEvent event) {
        ProductPayload payload = event.effectivePayload();
        boolean isDeleted = event.op().isDeleteOperation();

        String categoryName = null;
        if (payload.categoryId() != null) {
            categoryName = categoryCacheService.getCategoryName(payload.categoryId())
                    .orElse("Bilinmeyen Kategori");
        }

        Long lsn = event.source() != null ? event.source().lsn() : null;

        long startMs = System.currentTimeMillis();
        EnrichedProductEvent enriched = EnrichedProductEvent.of(payload, categoryName, isDeleted, lsn, event.op());
        long duration = System.currentTimeMillis() - startMs;

        log.info("[TRANSFORM] productId={} enriched=true category={} duration={}ms",
                payload.id(), categoryName, duration);

        return enriched;
    }
}
