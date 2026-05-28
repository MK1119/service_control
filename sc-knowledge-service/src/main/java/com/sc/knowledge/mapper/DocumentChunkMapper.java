package com.sc.knowledge.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sc.knowledge.entity.DocumentChunk;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface DocumentChunkMapper extends BaseMapper<DocumentChunk> {

    /**
     * List chunks by document ID ordered by chunk index.
     */
    @Select("SELECT * FROM t_document_chunk WHERE document_id = #{docId} AND deleted = 0 ORDER BY chunk_index ASC")
    List<DocumentChunk> listByDocument(@Param("docId") Long docId);

    /**
     * Delete all chunks for a given document (logical delete).
     */
    @Update("UPDATE t_document_chunk SET deleted = 1 WHERE document_id = #{docId}")
    int deleteByDocument(@Param("docId") Long docId);

    /**
     * Vector similarity search using pgvector cosine distance.
     * Returns the top N most similar chunks within a knowledge base.
     */
    @Select("SELECT * FROM t_document_chunk " +
            "WHERE knowledge_base_id = #{kbId} AND deleted = 0 " +
            "AND embedding IS NOT NULL " +
            "ORDER BY embedding <=> #{vector} ASC " +
            "LIMIT #{limit}")
    List<DocumentChunk> vectorSearch(@Param("kbId") Long kbId,
                                     @Param("vector") String vector,
                                     @Param("limit") int limit);

    /**
     * Hybrid search: vector similarity combined with keyword matching.
     * Uses pgvector for embedding search and ILIKE for keyword matching.
     */
    @Select("SELECT *, " +
            "(1 - (embedding <=> #{vector})) AS vector_score " +
            "FROM t_document_chunk " +
            "WHERE knowledge_base_id = #{kbId} AND deleted = 0 " +
            "AND embedding IS NOT NULL " +
            "AND content ILIKE CONCAT('%', #{keyword}, '%') " +
            "ORDER BY vector_score DESC " +
            "LIMIT #{limit}")
    List<DocumentChunk> hybridSearch(@Param("kbId") Long kbId,
                                     @Param("vector") String vector,
                                     @Param("keyword") String keyword,
                                     @Param("limit") int limit);
}
