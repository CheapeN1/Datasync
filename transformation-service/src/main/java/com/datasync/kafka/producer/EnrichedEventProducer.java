package com.datasync.kafka.producer;

import com.datasync.model.event.EnrichedProductEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

/**
 * ISP gereği ayrı bir interface: KafkaEventWriter (yazma işlemi).
 * Elasticsearch Sink Connector bu topic'i tüketir.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EnrichedEventProducer {

    @Value("${kafka.topic.enriched:products.enriched}")
    private String enrichedTopic;

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public void send(EnrichedProductEvent event) {
        String key = String.valueOf(event.id());
        String value;
        try {
            value = objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("EnrichedProductEvent JSON dönüşümü başarısız: " + event.id(), e);
        }

        CompletableFuture<SendResult<String, String>> future = kafkaTemplate.send(enrichedTopic, key, value);
        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("[PRODUCER] productId={} topic={} HATA: {}", event.id(), enrichedTopic, ex.getMessage());
            } else {
                log.info("[INDEX] productId={} action={} index=products result=SUCCESS partition={} offset={}",
                        event.id(),
                        event.isDeleted() ? "DELETE" : "UPSERT",
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset());
            }
        });
    }
}
