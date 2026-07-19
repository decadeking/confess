package com.xiaoyi.repository;

import com.xiaoyi.entity.Document;
import org.springframework.data.jpa.repository.JpaRepository;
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
}
