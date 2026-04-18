package com.datasync.service.impl;

import com.datasync.exception.IndexingException;
import com.datasync.mapper.ProductMapper;
import com.datasync.model.document.ProductDocument;
import com.datasync.model.event.EnrichedProductEvent;
import com.datasync.repository.elasticsearch.ProductDocumentRepository;
import com.datasync.service.ElasticsearchIndexWriter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class ElasticsearchIndexWriterImpl implements ElasticsearchIndexWriter {

    private final ProductDocumentRepository productDocumentRepository;
    private final ProductMapper productMapper;

    @Override
    public void index(EnrichedProductEvent event) {
        try {
            if (Boolean.TRUE.equals(event.isDeleted())) {
                productDocumentRepository.deleteById(String.valueOf(event.id()));
                log.info("[INDEX] productId={} action=DELETE index=products result=SUCCESS", event.id());
            } else {
                ProductDocument doc = productMapper.toDocument(event);
                productDocumentRepository.save(doc);
                log.info("[INDEX] productId={} action=UPSERT index=products result=SUCCESS", event.id());
            }
        } catch (Exception e) {
            throw new IndexingException("Elasticsearch yazma hatası productId=" + event.id(), e);
        }
    }
}
