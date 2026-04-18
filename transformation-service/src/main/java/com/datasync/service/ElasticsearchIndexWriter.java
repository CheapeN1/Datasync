package com.datasync.service;

import com.datasync.model.event.EnrichedProductEvent;

public interface ElasticsearchIndexWriter {
    void index(EnrichedProductEvent event);
}
