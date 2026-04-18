package com.datasync.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.List;

public record ConnectorStatusResponse(
        @JsonProperty("connector_name") String connectorName,
        @JsonProperty("state")          String state,
        @JsonProperty("worker_id")      String workerId,
        @JsonProperty("tasks")          List<TaskStatus> tasks,
        @JsonProperty("checked_at")     Instant checkedAt
) {
    public record TaskStatus(
            @JsonProperty("id")        int id,
            @JsonProperty("state")     String state,
            @JsonProperty("worker_id") String workerId
    ) {}
}
