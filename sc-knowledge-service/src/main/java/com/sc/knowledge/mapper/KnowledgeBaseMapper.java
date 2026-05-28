package com.sc.knowledge.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sc.knowledge.entity.KnowledgeBase;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface KnowledgeBaseMapper extends BaseMapper<KnowledgeBase> {

    /**
     * Count active documents in a knowledge base.
     */
    @Select("SELECT COUNT(*) FROM t_knowledge_document WHERE knowledge_base_id = #{kbId} AND deleted = 0")
    int countDocuments(@Param("kbId") Long kbId);

    /**
     * Sum chunk count across all documents in a knowledge base.
     */
    @Select("SELECT COALESCE(SUM(chunk_count), 0) FROM t_knowledge_document WHERE knowledge_base_id = #{kbId} AND deleted = 0 AND status = 'READY'")
    int sumChunkCount(@Param("kbId") Long kbId);
}
