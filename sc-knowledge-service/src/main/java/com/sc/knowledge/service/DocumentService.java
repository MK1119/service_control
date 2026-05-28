package com.sc.knowledge.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sc.knowledge.entity.KnowledgeDocument;
import org.springframework.web.multipart.MultipartFile;

/**
 * Document upload, parsing, and chunking operations.
 */
public interface DocumentService extends IService<KnowledgeDocument> {

    /**
     * Upload a document to a knowledge base and trigger processing.
     */
    KnowledgeDocument uploadDocument(Long knowledgeBaseId, MultipartFile file);

    /**
     * Page query documents within a knowledge base.
     */
    IPage<KnowledgeDocument> pageQuery(Long knowledgeBaseId, int page, int size);

    /**
     * Get a document by ID.
     */
    KnowledgeDocument getDocument(Long id);

    /**
     * Delete a document and its associated chunks.
     */
    boolean deleteDocument(Long id);

    /**
     * Re-process a failed document.
     */
    KnowledgeDocument reprocessDocument(Long documentId);

    /**
     * Parse document content from file.
     */
    String parseDocumentContent(String fileUrl, String fileType);

    /**
     * Split content into chunks based on strategy.
     */
    java.util.List<String> chunkContent(String content, String strategy, int chunkSize, int chunkOverlap);
}
