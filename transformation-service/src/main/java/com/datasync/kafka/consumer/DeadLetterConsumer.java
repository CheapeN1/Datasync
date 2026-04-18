package com.datasync.kafka.consumer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Dead Letter Queue consumer — başarısız event'leri loglar ve Redis'e kaydeder.
 * Operasyon ekibi bu kayıtları inceleyip manuel re-process yapabilir.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DeadLetterConsumer {

    private static final String FAILED_IDS_KEY = "sync:failed:product_ids";

    private final RedisTemplate<String, String> redisTemplate;

    @KafkaListener(
            topics = "${kafka.topic.dlq:products.dead-letter}",
            groupId = "datasync-dlq-handler"
    )
    public void handleDeadLetter(ConsumerRecord<String, String> record) {
        log.error("[DLQ] Dead letter alındı key={} partition={} offset={} value={}",
                record.key(), record.partition(), record.offset(),
                record.value() != null ? record.value().substring(0, Math.min(200, record.value().length())) : "null");

        if (record.key() != null) {
            redisTemplate.opsForSet().add(FAILED_IDS_KEY, record.key());
        }
    }
}
