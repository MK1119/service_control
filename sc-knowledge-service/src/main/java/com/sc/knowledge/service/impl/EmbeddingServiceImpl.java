package com.sc.knowledge.service.impl;

import dev.langchain4j.data.document.Metadata;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.EmbeddingModel;
import dev.langchain4j.model.openai.OpenAiEmbeddingModel;
import dev.langchain4j.model.ollama.OllamaEmbeddingModel;
import com.sc.common.exception.ServiceException;
import com.sc.knowledge.service.EmbeddingService;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
public class EmbeddingServiceImpl implements EmbeddingService {

    @Value("${knowledge.embedding.provider:openai}")
    private String provider;

    @Value("${knowledge.embedding.openai.base-url:https://api.openai.com}")
    private String openaiBaseUrl;

    @Value("${knowledge.embedding.openai.api-key:sk-xxx}")
    private String openaiApiKey;

    @Value("${knowledge.embedding.openai.model:text-embedding-3-small}")
    private String openaiModel;

    @Value("${knowledge.embedding.openai.dimensions:1536}")
    private int dimensions;

    @Value("${knowledge.embedding.ollama.base-url:http://localhost:11434}")
    private String ollamaBaseUrl;

    @Value("${knowledge.embedding.ollama.model:nomic-embed-text}")
    private String ollamaModel;

    private EmbeddingModel embeddingModel;

    @PostConstruct
    public void init() {
        switch (provider.toLowerCase()) {
            case "openai":
                this.embeddingModel = OpenAiEmbeddingModel.builder()
                        .baseUrl(openaiBaseUrl)
                        .apiKey(openaiApiKey)
                        .modelName(openaiModel)
                        .build();
                log.info("Initialized OpenAI embedding model: {}", openaiModel);
                break;

            case "ollama":
                this.embeddingModel = OllamaEmbeddingModel.builder()
                        .baseUrl(ollamaBaseUrl)
                        .modelName(ollamaModel)
                        .build();
                log.info("Initialized Ollama embedding model: {}", ollamaModel);
                break;

            default:
                throw new ServiceException(400, "Unsupported embedding provider: " + provider);
        }
    }

    @Override
    public List<Float> embed(String text) {
        if (text == null || text.isBlank()) {
            throw new ServiceException(400, "Text for embedding must not be empty");
        }
        try {
            TextSegment segment = TextSegment.from(text, Metadata.empty());
            Embedding embedding = embeddingModel.embed(segment).content();
            List<Float> vector = new ArrayList<>();
            for (float f : embedding.vector()) {
                vector.add(f);
            }
            return vector;
        } catch (Exception e) {
            log.error("Embedding generation failed: {}", e.getMessage());
            throw new ServiceException(500, "Embedding generation failed: " + e.getMessage());
        }
    }

    @Override
    public List<List<Float>> embedBatch(List<String> texts) {
        if (texts == null || texts.isEmpty()) {
            return List.of();
        }
        try {
            List<TextSegment> segments = texts.stream()
                    .filter(t -> t != null && !t.isBlank())
                    .map(t -> TextSegment.from(t, Metadata.empty()))
                    .toList();

            List<Embedding> embeddings = embeddingModel.embedAll(segments).contents();

            List<List<Float>> results = new ArrayList<>();
            for (Embedding emb : embeddings) {
                List<Float> vector = new ArrayList<>();
                for (float f : emb.vector()) {
                    vector.add(f);
                }
                results.add(vector);
            }
            return results;
        } catch (Exception e) {
            log.error("Batch embedding generation failed: {}", e.getMessage());
            throw new ServiceException(500, "Batch embedding generation failed: " + e.getMessage());
        }
    }

    @Override
    public int getDimensions() {
        return dimensions;
    }

    @Override
    public String toVectorString(List<Float> vector) {
        if (vector == null || vector.isEmpty()) {
            return "[]";
        }
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < vector.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(String.format("%.6f", vector.get(i)));
        }
        sb.append("]");
        return sb.toString();
    }

    @Override
    public double cosineSimilarity(List<Float> a, List<Float> b) {
        if (a == null || b == null || a.size() != b.size() || a.isEmpty()) {
            return 0.0;
        }

        double dotProduct = 0.0;
        double normA = 0.0;
        double normB = 0.0;

        for (int i = 0; i < a.size(); i++) {
            dotProduct += a.get(i) * b.get(i);
            normA += a.get(i) * a.get(i);
            normB += b.get(i) * b.get(i);
        }

        if (normA == 0.0 || normB == 0.0) {
            return 0.0;
        }

        return dotProduct / (Math.sqrt(normA) * Math.sqrt(normB));
    }
}
