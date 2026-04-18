package com.datasync.repository.elasticsearch;

import com.datasync.model.document.ProductDocument;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductDocumentRepository extends ElasticsearchRepository<ProductDocument, String> {

    List<ProductDocument> findByIsDeletedFalse();

    List<ProductDocument> findByCategoryId(Long categoryId);
}
