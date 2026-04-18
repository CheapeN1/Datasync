package com.datasync.service.impl;

import com.datasync.dto.response.ConnectorStatusResponse;
import com.datasync.exception.ConnectorException;
import com.datasync.service.ConnectorManagementService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class KafkaConnectManagementService implements ConnectorManagementService {

    @Value("${kafka.connect.url:http://localhost:8083}")
    private String kafkaConnectUrl;

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Override
    public List<ConnectorStatusResponse> getAllConnectorStatuses() {
        try {
            String[] connectors = restTemplate.getForObject(kafkaConnectUrl + "/connectors", String[].class);
            if (connectors == null) return List.of();

            List<ConnectorStatusResponse> statuses = new ArrayList<>();
            for (String name : connectors) {
                statuses.add(getConnectorStatus(name));
            }
            return statuses;
        } catch (RestClientException e) {
            throw new ConnectorException("Kafka Connect erişim hatası: " + e.getMessage(), e);
        }
    }

    @Override
    public ConnectorStatusResponse getConnectorStatus(String connectorName) {
        try {
            String url = kafkaConnectUrl + "/connectors/" + connectorName + "/status";
            String json = restTemplate.getForObject(url, String.class);
            JsonNode root = objectMapper.readTree(json);

            JsonNode connectorNode = root.path("connector");
            List<ConnectorStatusResponse.TaskStatus> tasks = new ArrayList<>();
            root.path("tasks").forEach(taskNode -> tasks.add(new ConnectorStatusResponse.TaskStatus(
                    taskNode.path("id").asInt(),
                    taskNode.path("state").asText(),
                    taskNode.path("worker_id").asText()
            )));

            return new ConnectorStatusResponse(
                    root.path("name").asText(),
                    connectorNode.path("state").asText(),
                    connectorNode.path("worker_id").asText(),
                    tasks,
                    Instant.now()
            );
        } catch (Exception e) {
            throw new ConnectorException("Connector durumu alınamadı: " + connectorName, e);
        }
    }

    @Override
    public void restartConnector(String connectorName) {
        try {
            String url = kafkaConnectUrl + "/connectors/" + connectorName + "/restart?includeTasks=true";
            restTemplate.postForObject(url, null, Void.class);
            log.info("[CONNECTOR] {} yeniden başlatıldı.", connectorName);
        } catch (RestClientException e) {
            throw new ConnectorException("Connector yeniden başlatılamadı: " + connectorName, e);
        }
    }
}
