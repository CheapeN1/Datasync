package com.datasync.model.event;

import com.datasync.model.enums.OperationType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.InputStream;

import static org.assertj.core.api.Assertions.assertThat;

class DebeziumProductEventTest {

    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
    }

    @Test
    void parseInsertEvent() throws Exception {
        DebeziumProductEvent event = loadFixture("product-insert-event.json");

        assertThat(event.op()).isEqualTo(OperationType.CREATE);
        assertThat(event.after()).isNotNull();
        assertThat(event.after().id()).isEqualTo(101L);
        assertThat(event.after().price()).isEqualTo(199.99);
        assertThat(event.before()).isNull();
        assertThat(event.isValid()).isTrue();
        assertThat(event.effectivePayload()).isEqualTo(event.after());
    }

    @Test
    void parseUpdateEvent() throws Exception {
        DebeziumProductEvent event = loadFixture("product-update-event.json");

        assertThat(event.op()).isEqualTo(OperationType.UPDATE);
        assertThat(event.before().price()).isEqualTo(199.99);
        assertThat(event.after().price()).isEqualTo(149.99);
        assertThat(event.effectivePayload()).isEqualTo(event.after());
        assertThat(event.source().lsn()).isEqualTo(12345679L);
    }

    @Test
    void parseDeleteEvent() throws Exception {
        DebeziumProductEvent event = loadFixture("product-delete-event.json");

        assertThat(event.op()).isEqualTo(OperationType.DELETE);
        assertThat(event.op().isDeleteOperation()).isTrue();
        assertThat(event.after()).isNull();
        assertThat(event.effectivePayload()).isEqualTo(event.before());
        assertThat(event.effectivePayload().id()).isEqualTo(101L);
    }

    @Test
    void invalidEventReturnsFalseIsValid() {
        DebeziumProductEvent event = new DebeziumProductEvent(null, null, null, null, null);
        assertThat(event.isValid()).isFalse();
    }

    private DebeziumProductEvent loadFixture(String filename) throws Exception {
        try (InputStream is = getClass().getResourceAsStream("/fixtures/" + filename)) {
            return objectMapper.readValue(is, DebeziumProductEvent.class);
        }
    }
}
