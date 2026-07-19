package com.xiaoyi.repository;

import com.xiaoyi.entity.Document;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface DocumentRepository extends JpaRepository<Document, Long> {

    /** 全文模糊搜索：MySQL FULLTEXT + LIKE 兜底 */
    @Query(value = "SELECT d.*, MATCH(d.title, d.content, d.tags) AGAINST(:keyword IN BOOLEAN MODE) AS relevance " +
           "FROM documents d WHERE d.user_id = :userId AND (" +
           "MATCH(d.title, d.content, d.tags) AGAINST(:keyword IN BOOLEAN MODE) > 0 " +
           "OR d.title LIKE CONCAT('%', :keyword, '%') " +
           "OR d.content LIKE CONCAT('%', :keyword, '%') " +
           "OR d.tags LIKE CONCAT('%', :keyword, '%')) " +
           "ORDER BY relevance DESC LIMIT :limit",
           nativeQuery = true)
    List<Document> searchByKeyword(@Param("userId") Long userId,
                                   @Param("keyword") String keyword,
                                   @Param("limit") int limit);

    List<Document> findByUserIdOrderByUpdatedAtDesc(Long userId);

    List<Document> findByUserIdAndCategoryOrderByUpdatedAtDesc(Long userId, String category);

    /** 查询用户所有分类 */
    @Query("SELECT DISTINCT d.category FROM Document d WHERE d.userId = :userId AND d.category IS NOT NULL")
    List<String> findCategoriesByUserId(@Param("userId") Long userId);

    /** FastAPI 向量化成功后更新状态 */
    @Modifying
    @Transactional
    @Query("UPDATE Document d SET d.vectorized = :status, d.chunkCount = :chunkCount, d.embeddedAt = CURRENT_TIMESTAMP WHERE d.id = :docId")
    int updateVectorizedStatus(@Param("docId") Long docId,
                                @Param("status") Integer status,
                                @Param("chunkCount") Integer chunkCount);
}
