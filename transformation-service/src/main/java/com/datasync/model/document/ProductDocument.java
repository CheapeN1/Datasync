package com.datasync.model.document;

import com.datasync.model.enums.OperationType;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.*;

import java.time.Instant;

/**
 * Elasticsearch "products" indeksindeki belge modeli.
 * Bu sınıf yalnızca model/document paketinde yaşar; controller'dan asla dönmez.
 * REST response'lar için dto/response/ProductResponse kullanılır.
 */
@Document(indexName = "products", createIndex = false)
@Setting(settingPath = "elasticsearch/products-index-mapping.json")
@Getter
@Setter
@Builder
public class ProductDocument {

    @Id
    private String id;

    @Field(type = FieldType.Text, analyzer = "turkish")
    private String name;

    @Field(type = FieldType.Text, analyzer = "turkish")
    private String description;

    @Field(type = FieldType.Scaled_Float, scalingFactor = 100)
    private Double price;

    @Field(type = FieldType.Integer)
    private Integer stock;

    @Field(name = "category_id", type = FieldType.Keyword)
    private Long categoryId;

    @Field(name = "category_name", type = FieldType.Keyword)
    private String categoryName;

    @Field(name = "is_deleted", type = FieldType.Boolean)
    private Boolean isDeleted;

    @Field(type = FieldType.Long)
    private Long lsn;

    @Field(name = "operation_type", type = FieldType.Keyword)
    private OperationType operationType;

    @Field(name = "updated_at", type = FieldType.Date, format = DateFormat.date_time)
    private Instant updatedAt;

    @Field(name = "synced_at", type = FieldType.Date, format = DateFormat.date_time)
    private Instant syncedAt;
}
