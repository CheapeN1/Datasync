package com.datasync.controller;

import com.datasync.dto.response.ConnectorStatusResponse;
import com.datasync.dto.response.PipelineHealthResponse;
import com.datasync.service.ConnectorManagementService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Pipeline sağlık durumu ve connector yönetimi için REST API.
 * Controller sadece HTTP katmanını yönetir; iş mantığı service'tedir.
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/sync")
@RequiredArgsConstructor
public class SyncController {

    private final ConnectorManagementService connectorManagementService;
    private final RedisTemplate<String, String> redisTemplate;

    @GetMapping("/health")
    public ResponseEntity<PipelineHealthResponse> getPipelineHealth() {
        List<ConnectorStatusResponse> statuses = connectorManagementService.getAllConnectorStatuses();

        String lagStr = (String) redisTemplate.opsForValue().get("pipeline:lag:current");
        Long lagMs = lagStr != null ? Long.parseLong(lagStr) : null;

        Set<String> failedIds = redisTemplate.opsForSet().members("sync:failed:product_ids");

        boolean allRunning = statuses.stream()
                .allMatch(s -> "RUNNING".equals(s.state()));

        return ResponseEntity.ok(new PipelineHealthResponse(
                allRunning ? "HEALTHY" : "DEGRADED",
                lagMs,
                failedIds != null ? List.copyOf(failedIds) : List.of(),
                statuses,
                Instant.now()
        ));
    }

    @GetMapping("/connectors")
    public ResponseEntity<List<ConnectorStatusResponse>> getConnectors() {
        return ResponseEntity.ok(connectorManagementService.getAllConnectorStatuses());
    }

    @GetMapping("/connectors/{name}")
    public ResponseEntity<ConnectorStatusResponse> getConnector(@PathVariable String name) {
        return ResponseEntity.ok(connectorManagementService.getConnectorStatus(name));
    }

    @PostMapping("/connectors/{name}/restart")
    public ResponseEntity<Void> restartConnector(@PathVariable String name) {
        log.info("[API] Connector yeniden başlatma isteği: {}", name);
        connectorManagementService.restartConnector(name);
        return ResponseEntity.accepted().build();
    }

    @DeleteMapping("/failed-ids")
    public ResponseEntity<Void> clearFailedIds() {
        redisTemplate.delete("sync:failed:product_ids");
        log.info("[API] Başarısız ID listesi temizlendi.");
        return ResponseEntity.noContent().build();
    }
}
