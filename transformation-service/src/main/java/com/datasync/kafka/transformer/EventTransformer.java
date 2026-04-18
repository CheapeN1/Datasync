package com.datasync.kafka.transformer;

import com.datasync.model.event.DebeziumProductEvent;
import com.datasync.model.event.EnrichedProductEvent;

/**
 * Open/Closed Principle: Yeni bir tablo için yeni bir implementasyon eklemek yeterli,
 * mevcut kod değişmez. Her tablo kendi transformer'ına sahip olur.
 */
public interface EventTransformer {

    /**
     * @return Bu transformer'ın işleyeceği Debezium tablo adı (ör. "products")
     */
    String supportedTable();

    /**
     * Ham Debezium event'ini zenginleştirilmiş event'e dönüştürür.
     */
    EnrichedProductEvent transform(DebeziumProductEvent event);
}
