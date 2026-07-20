package com.xiaoyi.repository;

import com.xiaoyi.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {
    List<ChatMessage> findByUserIdAndSessionIdOrderByTimestampAsc(Long userId, String sessionId);
    List<ChatMessage> findByUserIdOrderByTimestampDesc(Long userId);

    /** 列出用户所有会话（去重 sessionId），按最后一条消息时间倒序 */
    @Query("SELECT DISTINCT m.sessionId FROM ChatMessage m WHERE m.userId = :userId")
    List<String> findDistinctSessionIdsByUserId(@Param("userId") Long userId);

    /** 取某会话第一条 user 消息作为标题预览 */
    @Query("SELECT m FROM ChatMessage m WHERE m.userId = :userId AND m.sessionId = :sessionId AND m.role = com.xiaoyi.entity.ChatMessage$MessageRole.user ORDER BY m.timestamp ASC LIMIT 1")
    ChatMessage findFirstUserMessage(@Param("userId") Long userId, @Param("sessionId") String sessionId);

    /** 取某会话最后一条消息（用于时间戳） */
    @Query("SELECT m FROM ChatMessage m WHERE m.userId = :userId AND m.sessionId = :sessionId ORDER BY m.timestamp DESC LIMIT 1")
    ChatMessage findLastMessage(@Param("userId") Long userId, @Param("sessionId") String sessionId);

    /** 统计某会话消息数 */
    long countByUserIdAndSessionId(Long userId, String sessionId);

    /** 删除某会话所有消息 */
    @Modifying
    @Query("DELETE FROM ChatMessage m WHERE m.userId = :userId AND m.sessionId = :sessionId")
    int deleteByUserIdAndSessionId(@Param("userId") Long userId, @Param("sessionId") String sessionId);
}
