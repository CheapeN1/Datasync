package com.datasync.kafka.transformer;

import com.datasync.model.enums.OperationType;
import com.datasync.model.event.*;
import com.datasync.service.CategoryCacheService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductEventTransformerTest {

    @Mock
    private CategoryCacheService categoryCacheService;

    private ProductEventTransformer transformer;

    @BeforeEach
    void setUp() {
        transformer = new ProductEventTransformer(categoryCacheService);
    }

    @Test
    void transform_insertEvent_enrichesCategoryName() {
        when(categoryCacheService.getCategoryName(3L)).thenReturn(Optional.of("Spor"));

        ProductPayload payload = new ProductPayload(101L, "Test", "Açıklama", 199.99, 50, 3L, true, null, null);
        DebeziumSource source = new DebeziumSource("ecommerce", "products", 12345L, System.currentTimeMillis());
        DebeziumProductEvent event = new DebeziumProductEvent(null, payload, OperationType.CREATE, System.currentTimeMillis(), source);

        EnrichedProductEvent result = transformer.transform(event);

        assertThat(result.id()).isEqualTo(101L);
        assertThat(result.categoryName()).isEqualTo("Spor");
        assertThat(result.isDeleted()).isFalse();
        assertThat(result.lsn()).isEqualTo(12345L);
        assertThat(result.operationType()).isEqualTo(OperationType.CREATE);
    }

    @Test
    void transform_deleteEvent_setsIsDeletedTrue() {
        ProductPayload before = new ProductPayload(101L, "Test", null, 199.99, 50, null, true, null, null);
        DebeziumSource source = new DebeziumSource("ecommerce", "products", 99999L, System.currentTimeMillis());
        DebeziumProductEvent event = new DebeziumProductEvent(before, null, OperationType.DELETE, System.currentTimeMillis(), source);

        EnrichedProductEvent result = transformer.transform(event);

        assertThat(result.isDeleted()).isTrue();
        assertThat(result.id()).isEqualTo(101L);
    }

    @Test
    void transform_missingCategory_usesDefaultName() {
        when(categoryCacheService.getCategoryName(99L)).thenReturn(Optional.empty());

        ProductPayload payload = new ProductPayload(202L, "Ürün", null, 99.0, 10, 99L, true, null, null);
        DebeziumSource source = new DebeziumSource("ecommerce", "products", 1L, System.currentTimeMillis());
        DebeziumProductEvent event = new DebeziumProductEvent(null, payload, OperationType.UPDATE, System.currentTimeMillis(), source);

        EnrichedProductEvent result = transformer.transform(event);

        assertThat(result.categoryName()).isEqualTo("Bilinmeyen Kategori");
    }

    @Test
    void supportedTable_returnsProducts() {
        assertThat(transformer.supportedTable()).isEqualTo("products");
    }
}
