package com.datasync.model.event;

import com.datasync.model.enums.OperationType;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.time.format.DateTimeParseException;

/**
 * Transformation service'in "products.enriched" topic'ine yazdığı zenginleştirilmiş event.
 * Elasticsearch Sink Connector bu mesajı tüketip doğrudan indeksler.
 *
 * @param id           ürün ID'si (Kafka key + ES document ID)
 * @param name         ürün adı
 * @param description  açıklama
 * @param price        fiyat
 * @param stock        stok
 * @param categoryId   kategori ID
 * @param categoryName enrichment ile eklenen kategori adı
 * @param isDeleted    soft-delete bayrağı; DELETE operasyonunda true
 * @param lsn          kaynak PostgreSQL LSN (idempotency takibi)
 * @param operationType operasyon türü
 * @param updatedAt    kaynak DB güncelleme zamanı
 * @param syncedAt     transformation service'in işleme zamanı
 */
public record EnrichedProductEvent(
        @JsonProperty("id")             Long id,
        @JsonProperty("name")           String name,
        @JsonProperty("description")    String description,
        @JsonProperty("price")          Double price,
        @JsonProperty("stock")          Integer stock,
        @JsonProperty("category_id")    Long categoryId,
        @JsonProperty("category_name")  String categoryName,
        @JsonProperty("is_deleted")     Boolean isDeleted,
        @JsonProperty("lsn")            Long lsn,
        @JsonProperty("operation_type") OperationType operationType,
        @JsonProperty("updated_at")     Instant updatedAt,
        @JsonProperty("synced_at")      Instant syncedAt
) {
    private static Instant parseInstant(String value) {
        if (value == null) return Instant.now();
        try {
            return Instant.parse(value);
        } catch (DateTimeParseException e) {
            try {
                return Instant.ofEpochMilli(Long.parseLong(value));
            } catch (NumberFormatException ex) {
                return Instant.now();
            }
        }
    }

    public static EnrichedProductEvent of(
            ProductPayload payload,
            String categoryName,
            boolean isDeleted,
            Long lsn,
            OperationType operationType
    ) {
        return new EnrichedProductEvent(
                payload.id(),
                payload.name(),
                payload.description(),
                payload.price(),
                payload.stock(),
                payload.categoryId(),
                categoryName,
                isDeleted,
                lsn,
                operationType,
                parseInstant(payload.updatedAt()),
                Instant.now()
        );
    }
}
