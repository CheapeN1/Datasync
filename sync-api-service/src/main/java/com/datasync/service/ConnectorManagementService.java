package com.datasync.service;

import com.datasync.dto.response.ConnectorStatusResponse;

import java.util.List;

public interface ConnectorManagementService {

    List<ConnectorStatusResponse> getAllConnectorStatuses();

    ConnectorStatusResponse getConnectorStatus(String connectorName);

    void restartConnector(String connectorName);
}
