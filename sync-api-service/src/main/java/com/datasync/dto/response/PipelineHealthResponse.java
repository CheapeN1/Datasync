package com.datasync.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.List;

public record PipelineHealthResponse(
        @JsonProperty("status")             String status,
        @JsonProperty("pipeline_lag_ms")    Long pipelineLagMs,
        @JsonProperty("failed_product_ids") List<String> failedProductIds,
        @JsonProperty("connector_statuses") List<ConnectorStatusResponse> connectorStatuses,
        @JsonProperty("checked_at")         Instant checkedAt
) {}
