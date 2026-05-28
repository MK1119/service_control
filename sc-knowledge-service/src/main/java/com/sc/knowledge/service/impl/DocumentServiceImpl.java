package com.sc.knowledge.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sc.common.exception.ServiceException;
import com.sc.knowledge.entity.DocumentChunk;
import com.sc.knowledge.entity.KnowledgeBase;
import com.sc.knowledge.entity.KnowledgeDocument;
import com.sc.knowledge.mapper.DocumentChunkMapper;
import com.sc.knowledge.mapper.KnowledgeBaseMapper;
import com.sc.knowledge.mapper.KnowledgeDocumentMapper;
import com.sc.knowledge.service.DocumentService;
import com.sc.knowledge.service.EmbeddingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentServiceImpl extends ServiceImpl<KnowledgeDocumentMapper, KnowledgeDocument>
        implements DocumentService {

    private final KnowledgeBaseMapper knowledgeBaseMapper;
    private final KnowledgeDocumentMapper documentMapper;
    private final DocumentChunkMapper chunkMapper;
    private final EmbeddingService embeddingService;

    @Value("${storage.local.base-path:./uploads/knowledge}")
    private String storageBasePath;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public KnowledgeDocument uploadDocument(Long knowledgeBaseId, MultipartFile file) {
        // Validate knowledge base exists
        KnowledgeBase kb = knowledgeBaseMapper.selectById(knowledgeBaseId);
        if (kb == null) {
            throw new ServiceException(404, "Knowledge base not found: " + knowledgeBaseId);
        }

        // Validate file type
        String originalFilename = file.getOriginalFilename();
        String fileType = getFileType(originalFilename);
        if (!isSupportedFileType(fileType)) {
            throw new ServiceException(400, "Unsupported file type: " + fileType);
        }

        // Save file to storage
        String fileUrl = saveFile(knowledgeBaseId, file, originalFilename);

        // Create document record
        KnowledgeDocument document = new KnowledgeDocument();
        document.setKnowledgeBaseId(knowledgeBaseId);
        document.setTenantId(kb.getTenantId());
        document.setName(originalFilename);
        document.setFileType(fileType);
        document.setFileUrl(fileUrl);
        document.setFileSize(file.getSize());
        document.setChunkCount(0);
        document.setTokenCount(0);
        document.setStatus("PROCESSING");
        document.setChunkStrategy(kb.getChunkStrategy());
        save(document);

        // Trigger async processing
        processDocumentAsync(document, kb);

        log.info("Uploaded document: id={}, name={}, knowledgeBaseId={}", document.getId(), originalFilename, knowledgeBaseId);
        return document;
    }

    @Async
    public void processDocumentAsync(KnowledgeDocument document, KnowledgeBase kb) {
        try {
            // Parse content
            String content = parseDocumentContent(document.getFileUrl(), document.getFileType());
            if (StrUtil.isBlank(content)) {
                updateDocStatus(document.getId(), "FAILED", "Empty document content");
                return;
            }

            // Count tokens (approximate: 1 token ~ 4 chars)
            int tokenCount = content.length() / 4;
            document.setTokenCount(tokenCount);

            // Chunk content
            List<String> chunks = chunkContent(content, document.getChunkStrategy(),
                    kb.getChunkSize(), kb.getChunkOverlap());

            // Generate embeddings and store chunks
            int chunkIndex = 0;
            for (String chunkText : chunks) {
                if (StrUtil.isBlank(chunkText)) {
                    continue;
                }

                List<Float> embedding = embeddingService.embed(chunkText);
                String vectorStr = embeddingService.toVectorString(embedding);

                DocumentChunk chunk = new DocumentChunk();
                chunk.setDocumentId(document.getId());
                chunk.setKnowledgeBaseId(document.getKnowledgeBaseId());
                chunk.setTenantId(document.getTenantId());
                chunk.setContent(chunkText);
                chunk.setTokenCount(chunkText.length() / 4);
                chunk.setChunkIndex(chunkIndex++);
                chunk.setEmbedding(vectorStr);
                chunk.setMetadata("{\"source\":\"" + document.getName() + "\",\"fileType\":\"" + document.getFileType() + "\"}");
                chunkMapper.insert(chunk);
            }

            // Update document status
            document.setChunkCount(chunkIndex);
            updateDocStatus(document.getId(), "READY", null);

            log.info("Processed document id={}: chunks={}, tokens={}", document.getId(), chunkIndex, tokenCount);
        } catch (Exception e) {
            log.error("Failed to process document id={}: {}", document.getId(), e.getMessage(), e);
            updateDocStatus(document.getId(), "FAILED", e.getMessage());
        }
    }

    @Override
    public IPage<KnowledgeDocument> pageQuery(Long knowledgeBaseId, int page, int size) {
        LambdaQueryWrapper<KnowledgeDocument> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(KnowledgeDocument::getKnowledgeBaseId, knowledgeBaseId);
        wrapper.orderByDesc(KnowledgeDocument::getCreatedAt);
        return page(new Page<>(page, size), wrapper);
    }

    @Override
    public KnowledgeDocument getDocument(Long id) {
        KnowledgeDocument doc = getById(id);
        if (doc == null) {
            throw new ServiceException(404, "Document not found: " + id);
        }
        return doc;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteDocument(Long id) {
        // Delete associated chunks first
        chunkMapper.deleteByDocument(id);
        // Delete document file from storage
        KnowledgeDocument doc = getById(id);
        if (doc != null && StrUtil.isNotBlank(doc.getFileUrl())) {
            deleteFile(doc.getFileUrl());
        }
        // Logical delete document
        boolean result = removeById(id);
        log.info("Deleted document id={}, success={}", id, result);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public KnowledgeDocument reprocessDocument(Long documentId) {
        KnowledgeDocument doc = getDocument(documentId);
        KnowledgeBase kb = knowledgeBaseMapper.selectById(doc.getKnowledgeBaseId());
        if (kb == null) {
            throw new ServiceException(404, "Knowledge base not found: " + doc.getKnowledgeBaseId());
        }

        // Delete old chunks
        chunkMapper.deleteByDocument(documentId);

        // Reset status and reprocess
        doc.setStatus("PROCESSING");
        doc.setErrorMessage(null);
        updateById(doc);

        processDocumentAsync(doc, kb);
        return doc;
    }

    @Override
    public String parseDocumentContent(String fileUrl, String fileType) {
        try {
            Path filePath = Paths.get(fileUrl);
            if (!Files.exists(filePath)) {
                throw new ServiceException(404, "File not found: " + fileUrl);
            }

            byte[] bytes = Files.readAllBytes(filePath);

            switch (fileType.toUpperCase()) {
                case "TXT":
                case "MD":
                    return new String(bytes, StandardCharsets.UTF_8);

                case "PDF":
                    return parsePdf(bytes);

                case "DOCX":
                    return parseDocx(bytes);

                case "HTML":
                    return parseHtml(bytes);

                default:
                    throw new ServiceException(400, "Unsupported file type for parsing: " + fileType);
            }
        } catch (ServiceException e) {
            throw e;
        } catch (IOException e) {
            throw new ServiceException(500, "Failed to read file: " + e.getMessage());
        }
    }

    @Override
    public List<String> chunkContent(String content, String strategy, int chunkSize, int chunkOverlap) {
        if (StrUtil.isBlank(content)) {
            return List.of();
        }

        switch (strategy.toLowerCase()) {
            case "sentence":
                return sentenceChunk(content, chunkSize, chunkOverlap);
            case "fixed":
            default:
                return fixedSizeChunk(content, chunkSize, chunkOverlap);
        }
    }

    // ==================== Private Helpers ====================

    private List<String> fixedSizeChunk(String content, int chunkSize, int chunkOverlap) {
        List<String> chunks = new ArrayList<>();
        int contentLength = content.length();

        if (contentLength <= chunkSize) {
            chunks.add(content.trim());
            return chunks;
        }

        int start = 0;
        while (start < contentLength) {
            int end = Math.min(start + chunkSize, contentLength);

            // Try to break at a word boundary or sentence boundary
            if (end < contentLength) {
                // Look for sentence end
                int lastPeriod = content.lastIndexOf('.', end);
                int lastNewline = content.lastIndexOf('\n', end);
                int breakPoint = Math.max(lastPeriod, lastNewline);

                if (breakPoint > start + chunkSize / 2) {
                    end = breakPoint + 1;
                }
            }

            String chunk = content.substring(start, end).trim();
            if (!chunk.isEmpty()) {
                chunks.add(chunk);
            }

            // Move start forward, accounting for overlap
            start = end - chunkOverlap;
            if (start <= chunks.size() > 0 ? content.indexOf(chunks.get(chunks.size() - 1)) : 0) {
                start = end;
            }
        }

        return chunks;
    }

    private List<String> sentenceChunk(String content, int maxSentences, int overlapSentences) {
        List<String> chunks = new ArrayList<>();

        // Split into sentences using regex
        String[] sentences = content.split("(?<=[.!?])\\s+");
        int totalSentences = sentences.length;

        if (totalSentences <= maxSentences) {
            chunks.add(content.trim());
            return chunks;
        }

        int start = 0;
        while (start < totalSentences) {
            int end = Math.min(start + maxSentences, totalSentences);

            StringBuilder chunkBuilder = new StringBuilder();
            for (int i = start; i < end; i++) {
                if (chunkBuilder.length() > 0) {
                    chunkBuilder.append(" ");
                }
                chunkBuilder.append(sentences[i]);
            }

            String chunk = chunkBuilder.toString().trim();
            if (!chunk.isEmpty()) {
                chunks.add(chunk);
            }

            // Move forward with overlap
            start = end - overlapSentences;
            if (start <= 0) {
                start = end;
            }
        }

        return chunks;
    }

    private String saveFile(Long knowledgeBaseId, MultipartFile file, String originalFilename) {
        try {
            String subDir = knowledgeBaseId + "/" + LocalDateTime.now().getYear() + "/" + LocalDateTime.now().getMonthValue();
            Path dirPath = Paths.get(storageBasePath, subDir);
            Files.createDirectories(dirPath);

            String storedFilename = UUID.randomUUID().toString() + "_" + originalFilename;
            Path filePath = dirPath.resolve(storedFilename);
            file.transferTo(filePath.toFile());

            return filePath.toAbsolutePath().toString();
        } catch (IOException e) {
            throw new ServiceException(500, "Failed to save file: " + e.getMessage());
        }
    }

    private void deleteFile(String fileUrl) {
        try {
            Path path = Paths.get(fileUrl);
            Files.deleteIfExists(path);
        } catch (IOException e) {
            log.warn("Failed to delete file: {}", fileUrl, e);
        }
    }

    private void updateDocStatus(Long docId, String status, String errorMessage) {
        KnowledgeDocument update = new KnowledgeDocument();
        update.setId(docId);
        update.setStatus(status);
        update.setErrorMessage(errorMessage);
        updateById(update);
    }

    private String getFileType(String filename) {
        if (StrUtil.isBlank(filename)) {
            return "";
        }
        int dotIndex = filename.lastIndexOf('.');
        if (dotIndex < 0) {
            return "";
        }
        return filename.substring(dotIndex + 1).toUpperCase();
    }

    private boolean isSupportedFileType(String fileType) {
        return List.of("PDF", "TXT", "MD", "DOCX", "HTML").contains(fileType.toUpperCase());
    }

    private String parsePdf(byte[] bytes) {
        // Simple text extraction - in production, use Apache PDFBox or Tika
        try {
            org.apache.tika.parser.AutoDetectParser parser = new org.apache.tika.parser.AutoDetectParser();
            org.apache.tika.metadata.Metadata metadata = new org.apache.tika.metadata.Metadata();
            org.apache.tika.sax.BodyContentHandler handler = new org.apache.tika.sax.BodyContentHandler();
            parser.parse(new java.io.ByteArrayInputStream(bytes), handler, metadata);
            return handler.toString();
        } catch (Exception e) {
            throw new ServiceException(500, "Failed to parse PDF: " + e.getMessage());
        }
    }

    private String parseDocx(byte[] bytes) {
        try {
            org.apache.tika.parser.AutoDetectParser parser = new org.apache.tika.parser.AutoDetectParser();
            org.apache.tika.metadata.Metadata metadata = new org.apache.tika.metadata.Metadata();
            org.apache.tika.sax.BodyContentHandler handler = new org.apache.tika.sax.BodyContentHandler();
            parser.parse(new java.io.ByteArrayInputStream(bytes), handler, metadata);
            return handler.toString();
        } catch (Exception e) {
            throw new ServiceException(500, "Failed to parse DOCX: " + e.getMessage());
        }
    }

    private String parseHtml(byte[] bytes) {
        try {
            org.apache.tika.parser.AutoDetectParser parser = new org.apache.tika.parser.AutoDetectParser();
            org.apache.tika.metadata.Metadata metadata = new org.apache.tika.metadata.Metadata();
            org.apache.tika.sax.BodyContentHandler handler = new org.apache.tika.sax.BodyContentHandler();
            parser.parse(new java.io.ByteArrayInputStream(bytes), handler, metadata);
            return handler.toString();
        } catch (Exception e) {
            throw new ServiceException(500, "Failed to parse HTML: " + e.getMessage());
        }
    }
}
