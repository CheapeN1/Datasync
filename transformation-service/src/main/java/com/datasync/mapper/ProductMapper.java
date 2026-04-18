package com.datasync.mapper;

import com.datasync.model.document.ProductDocument;
import com.datasync.model.event.EnrichedProductEvent;
import org.springframework.stereotype.Component;

@Component
public class ProductMapper {

    public ProductDocument toDocument(EnrichedProductEvent event) {
        return ProductDocument.builder()
                .id(String.valueOf(event.id()))
                .name(event.name())
                .description(event.description())
                .price(event.price())
                .stock(event.stock())
                .categoryId(event.categoryId())
                .categoryName(event.categoryName())
                .isDeleted(event.isDeleted())
                .lsn(event.lsn())
                .operationType(event.operationType())
                .updatedAt(event.updatedAt())
                .syncedAt(event.syncedAt())
                .build();
    }
}
