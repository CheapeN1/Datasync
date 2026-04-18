package com.datasync.model.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Debezium event'indeki "before" / "after" bölümü.
 * @JsonIgnoreProperties(ignoreUnknown = true) sayesinde schema evolution'da
 * yeni kolonlar eklendiğinde parse hatası oluşmaz.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ProductPayload(
        @JsonProperty("id")          Long id,
        @JsonProperty("name")        String name,
        @JsonProperty("description") String description,
        @JsonProperty("price")       Double price,
        @JsonProperty("stock")       Integer stock,
        @JsonProperty("category_id") Long categoryId,
        @JsonProperty("is_active")   Boolean isActive,
        @JsonProperty("created_at")  String createdAt,   // TIMESTAMPTZ → ISO string veya epoch ms
        @JsonProperty("updated_at")  String updatedAt
) {}
