package com.sc.knowledge.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sc.knowledge.entity.KnowledgeDocument;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface KnowledgeDocumentMapper extends BaseMapper<KnowledgeDocument> {

    /**
     * List documents by knowledge base ID ordered by creation time.
     */
    @Select("SELECT * FROM t_knowledge_document WHERE knowledge_base_id = #{kbId} AND deleted = 0 ORDER BY created_at DESC")
    List<KnowledgeDocument> listByKnowledgeBase(@Param("kbId") Long kbId);

    /**
     * Count documents by knowledge base ID and status.
     */
    @Select("SELECT COUNT(*) FROM t_knowledge_document WHERE knowledge_base_id = #{kbId} AND status = #{status} AND deleted = 0")
    int countByStatus(@Param("kbId") Long kbId, @Param("status") String status);
}
