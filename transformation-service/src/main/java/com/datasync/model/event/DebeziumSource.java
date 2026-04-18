package com.datasync.model.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Debezium event zarfının "source" bölümü.
 * @param db       kaynak veritabanı adı
 * @param table    kaynak tablo adı
 * @param lsn      PostgreSQL Log Sequence Number — idempotency için kullanılır
 * @param tsMs     kaynak DB'de olayın gerçekleştiği zaman (epoch ms)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record DebeziumSource(
        @JsonProperty("db")      String db,
        @JsonProperty("table")   String table,
        @JsonProperty("lsn")     Long lsn,
        @JsonProperty("ts_ms")   Long tsMs
) {}
