package com.datasync.kafka.consumer;

import com.datasync.exception.EnrichmentException;
import com.datasync.exception.EventParsingException;
import com.datasync.kafka.producer.EnrichedEventProducer;
import com.datasync.kafka.transformer.EventTransformer;
import com.datasync.kafka.transformer.EventTransformerRegistry;
import com.datasync.model.event.DebeziumProductEvent;
import com.datasync.model.event.EnrichedProductEvent;
import com.datasync.service.ElasticsearchIndexWriter;
import com.datasync.service.IdempotencyChecker;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.retrytopic.TopicSuffixingStrategy;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.retry.annotation.Backoff;
import org.springframework.stereotype.Component;

/**
 * Debezium'un yazdığı "db.public.products" topic'ini tüketir.
 *
 * Pipeline:
 *   1. Parse   — Debezium JSON → DebeziumProductEvent
 *   2. Idempotency — LSN zaten işlendiyse atla
 *   3. Transform — ProductEventTransformer (enrich, kategori adı)
 *   4. Kafka   — products.enriched topic'ine yaz (downstream consumers için)
 *   5. ES      — Elasticsearch'e doğrudan yaz (Kafka Connect ES Sink'e gerek kalmaz)
 *
 * @RetryableTopic: 3 deneme (1s → 5s → 30s), sonrasında DLQ.
 */
@Slf4j
@Component
public class DebeziumProductEventConsumer {

    private static final String DEFAULT_TABLE = "products";

    private final ObjectMapper objectMapper;
    private final IdempotencyChecker idempotencyChecker;
    private final EventTransformerRegistry transformerRegistry;
    private final EnrichedEventProducer enrichedEventProducer;
    private final ElasticsearchIndexWriter elasticsearchIndexWriter;
    private final Counter processedCounter;
    private final Counter duplicateCounter;
    private final Counter errorCounter;
    private final Timer processingTimer;

    public DebeziumProductEventConsumer(
            ObjectMapper objectMapper,
            IdempotencyChecker idempotencyChecker,
            EventTransformerRegistry transformerRegistry,
            EnrichedEventProducer enrichedEventProducer,
            ElasticsearchIndexWriter elasticsearchIndexWriter,
            MeterRegistry meterRegistry
    ) {
        this.objectMapper = objectMapper;
        this.idempotencyChecker = idempotencyChecker;
        this.transformerRegistry = transformerRegistry;
        this.enrichedEventProducer = enrichedEventProducer;
        this.elasticsearchIndexWriter = elasticsearchIndexWriter;
        this.processedCounter = Counter.builder("cdc.events.processed")
                .tag("table", DEFAULT_TABLE).register(meterRegistry);
        this.duplicateCounter = Counter.builder("cdc.events.duplicate")
                .tag("table", DEFAULT_TABLE).register(meterRegistry);
        this.errorCounter = Counter.builder("cdc.events.error")
                .tag("table", DEFAULT_TABLE).register(meterRegistry);
        this.processingTimer = Timer.builder("cdc.processing.duration")
                .tag("table", DEFAULT_TABLE)
                .publishPercentileHistogram()
                .register(meterRegistry);
    }

    @RetryableTopic(
            attempts = "3",
            backoff = @Backoff(delay = 1000, multiplier = 5, maxDelay = 30000),
            topicSuffixingStrategy = TopicSuffixingStrategy.SUFFIX_WITH_INDEX_VALUE,
            dltTopicSuffix = "-dead-letter",
            autoCreateTopics = "true"
    )
    @KafkaListener(
            topics = "${kafka.topic.source:db.public.products}",
            groupId = "${kafka.consumer.group-id:datasync-transformation}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void consume(
            ConsumerRecord<String, String> record,
            @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
            @Header(KafkaHeaders.OFFSET) long offset
    ) {
        processingTimer.record(() -> processRecord(record, partition, offset));
    }

    private void processRecord(ConsumerRecord<String, String> record, int partition, long offset) {
        try {
            if (record.value() == null) {
                log.warn("[CDC] TOMBSTONE alındı key={} partition={} offset={}", record.key(), partition, offset);
                return;
            }

            DebeziumProductEvent event = parseEvent(record.value());

            if (!event.isValid()) {
                log.warn("[CDC] Geçersiz event atlandı key={} partition={} offset={}", record.key(), partition, offset);
                return;
            }

            Long lsn = event.source() != null ? event.source().lsn() : null;
            String table = event.source() != null ? event.source().table() : DEFAULT_TABLE;

            log.info("[CDC] op={} table={} id={} lsn={} partition={} offset={}",
                    event.op(), table, event.effectivePayload().id(), lsn, partition, offset);

            if (lsn != null && idempotencyChecker.isDuplicate(lsn)) {
                duplicateCounter.increment();
                log.info("[CDC] DUPLICATE atlandı lsn={} id={}", lsn, event.effectivePayload().id());
                return;
            }

            EventTransformer transformer = transformerRegistry.find(table)
                    .orElseThrow(() -> new EnrichmentException("Desteklenmeyen tablo: " + table));

            EnrichedProductEvent enriched = transformer.transform(event);

            enrichedEventProducer.send(enriched);
            elasticsearchIndexWriter.index(enriched);

            if (lsn != null) {
                idempotencyChecker.markAsProcessed(lsn);
            }

            processedCounter.increment();
        } catch (Exception e) {
            errorCounter.increment();
            log.error("[CDC] Event işleme hatası partition={} offset={}: {}", partition, offset, e.getMessage(), e);
            throw e;
        }
    }

    private DebeziumProductEvent parseEvent(String json) {
        try {
            return objectMapper.readValue(json, DebeziumProductEvent.class);
        } catch (JsonProcessingException e) {
            throw new EventParsingException("Debezium event parse hatası: " + e.getMessage(), e);
        }
    }
}
