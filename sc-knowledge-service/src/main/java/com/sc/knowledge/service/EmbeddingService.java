package com.sc.knowledge.service;

import java.util.List;

/**
 * Embedding generation service.
 * Generates vector embeddings for text using configured model (OpenAI/local).
 */
public interface EmbeddingService {

    /**
     * Generate embedding vector for a single text.
     *
     * @param text the input text
     * @return the embedding vector as a list of floats
     */
    List<Float> embed(String text);

    /**
     * Generate embedding vectors for multiple texts in batch.
     *
     * @param texts the list of input texts
     * @return list of embedding vectors
     */
    List<List<Float>> embedBatch(List<String> texts);

    /**
     * Get the dimension of the embedding model.
     */
    int getDimensions();

    /**
     * Format embedding vector as pgvector-compatible string.
     *
     * @param vector the embedding vector
     * @return string representation like "[0.1,0.2,0.3]"
     */
    String toVectorString(List<Float> vector);

    /**
     * Calculate cosine similarity between two vectors.
     */
    double cosineSimilarity(List<Float> a, List<Float> b);
}
