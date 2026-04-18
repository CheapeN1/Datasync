package com.datasync.model.event;

import com.datasync.model.enums.OperationType;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Debezium'un Kafka'ya yazdığı ham CDC event zarfı.
 *
 * ExtractNewRecordState SMT (unwrap) uygulandığında "before"/"after" envelope
 * kaldırılıp düzleştirilmiş formata dönüşür; bu sınıf SMT öncesi tam zarfı temsil eder.
 * Consumer, connector konfigürasyonuna göre iki format arasında geçiş yapabilir.
 *
 * @param before   değişiklik öncesi veri (UPDATE/DELETE'de dolu)
 * @param after    değişiklik sonrası veri (INSERT/UPDATE'de dolu, DELETE'de null)
 * @param op       operasyon kodu (c/u/d/r)
 * @param tsMs     Debezium'un event'i ürettiği zaman (epoch ms)
 * @param source   kaynak meta verisi (db, table, lsn)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record DebeziumProductEvent(
        @JsonProperty("before")  ProductPayload before,
        @JsonProperty("after")   ProductPayload after,
        @JsonProperty("op")      OperationType op,
        @JsonProperty("ts_ms")   Long tsMs,
        @JsonProperty("source")  DebeziumSource source
) {
    /** Payload döndürür: yazma işlemlerinde "after", silimlerde "before". */
    public ProductPayload effectivePayload() {
        return (op != null && op.isDeleteOperation()) ? before : after;
    }

    public boolean isValid() {
        return op != null && effectivePayload() != null && effectivePayload().id() != null;
    }
}
