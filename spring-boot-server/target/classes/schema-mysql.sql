-- ===== XiaoYi MySQL Schema (Offline Mode) =====

CREATE DATABASE IF NOT EXISTS xiaoyi_offline
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE xiaoyi_offline;

-- 用户表
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    nickname VARCHAR(100),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 笔记表
CREATE TABLE IF NOT EXISTS notes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(255) NOT NULL DEFAULT '未命名笔记',
    content TEXT,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user_id (user_id),
    INDEX idx_updated_at (updated_at),
    FULLTEXT INDEX ft_content (title, content),
    CONSTRAINT fk_notes_user FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 学习文档表（离线结构化知识库）
CREATE TABLE IF NOT EXISTS documents (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(500) NOT NULL,
    content LONGTEXT NOT NULL,
    category VARCHAR(100),
    tags VARCHAR(500),
    source_type VARCHAR(50) DEFAULT 'manual',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user_id (user_id),
    INDEX idx_category (category),
    FULLTEXT INDEX ft_doc_content (title, content, tags),
    CONSTRAINT fk_documents_user FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 离线对话记录表
CREATE TABLE IF NOT EXISTS chat_messages_offline (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    session_id VARCHAR(64) NOT NULL,
    role ENUM('user', 'assistant') NOT NULL,
    content TEXT NOT NULL,
    matched_doc_id BIGINT,
    timestamp BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user_session (user_id, session_id),
    INDEX idx_timestamp (timestamp),
    CONSTRAINT fk_chat_offline_user FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


INSERT INTO users (username, password, nickname)
VALUES 
('decade', '$2a$10$Z8H4wO5X9yR7cF2dE3aB6e0gH1jK2lM3nO4pQ5rS6tU7vW8xY9z', '智能体开发调试账号'),
('test_user01', '$2a$10$A7B6C5D4E3F2G1H0I9J8K7L6M5N4O3P2Q1R0S9T8U7V6W5X4Y3Z', '知识库测试用户');

-- 2. 插入Agent开发相关笔记（开发备忘、调试记录）
INSERT INTO notes (user_id, title, content)
VALUES 
(1, 'FastAPI Agent开发调试笔记', '1. RAG检索逻辑：先PG向量匹配，再MySQL全文检索兜底；\n2. Redis存储会话短期记忆，过期时间30分钟；\n3. 向量分片阈值：单文档超过2000字符自动拆分；\n4. 前端代理/api转发后端8000端口'),
(1, 'Pgvector向量库部署踩坑', 'Docker镜像pgvector/pgvector:pg16，必须执行CREATE EXTENSION vector；\n向量维度1536适配OpenAI Embedding；\n相似度阈值0.7过滤无关知识库文档'),
(2, '个人学习笔记-SpringBoot后端', '用户鉴权JWT，有效期2小时；文档分页查询每页10条，支持分类、标签筛选');

-- 3. 插入结构化知识库文档（Agent问答检索核心素材，RAG数据源）
INSERT INTO documents (user_id, title, content, category, tags, source_type)
VALUES 
(
    1,
    'RAG智能体完整实现流程',
    'RAG检索增强生成分为4阶段：1.文档加载与文本分片；2.Embedding向量化存入PG向量库；3.用户提问向量化相似度匹配知识库；4.检索结果拼接上下文送入大模型生成回答。本项目使用pgvector做向量存储，MySQL存储原始文档，Redis缓存高频问答。',
    'AI智能体开发',
    'RAG,FastAPI,向量检索,pgvector',
    'manual'
),
(
    1,
    'XiaoYi Agent会话上下文管理规范',
    '单session最多保留10轮对话上下文，超过自动截断最早记录；对话缓存存入Redis Key=session_id，TTL=1800s；每次回答记录匹配到的知识库文档ID，用于溯源展示；离线对话持久化存入chat_messages_offline表。',
    '会话记忆模块',
    '上下文,Redis,对话持久化,session',
    'manual'
),
(
    2,
    'MySQL全文检索使用指南',
    'MySQL FULLTEXT索引支持标题、内容多字段联合检索，MATCH AGAINST实现关键词模糊匹配；适用于向量检索无匹配结果时兜底检索知识库文档；支持中文utf8mb4字符集。',
    '数据库使用',
    'mysql,全文检索,知识库兜底',
    'import'
);

-- 4. 插入Agent对话记录（模拟用户问答、知识库匹配溯源，完整会话示例）
-- 会话1：dev_agent调试RAG检索功能
INSERT INTO chat_messages_offline (user_id, session_id, role, content, matched_doc_id, timestamp)
VALUES
(1, 'session_agent_dev_001', 'user', '这个项目的RAG流程是怎么实现的？', 1, 1752672000000),
(1, 'session_agent_dev_001', 'assistant', '本项目RAG分为四步：1.文档分片；2.向量入库pgvector；3.提问相似度匹配知识库；4.上下文拼接给大模型生成答案，向量库存储向量，MySQL保存原始文档。', 1, 1752672003200),
(1, 'session_agent_dev_001', 'user', '会话上下文存在哪里，怎么持久化？', 2, 1752672010100),
(1, 'session_agent_dev_001', 'assistant', '短期上下文存入Redis，30分钟过期；所有对话记录会持久化到chat_messages_offline表，单会话最多保留10轮对话避免上下文过长。', 2, 1752672013500),
-- 会话2：普通用户知识库提问
(2, 'session_user_test_001', 'user', 'MySQL全文检索可以用来检索知识库吗？', 3, 1752673000000),
(2, 'session_user_test_001', 'assistant', '可以，项目中给documents表建立了全文索引，当向量检索匹配度不足时，会使用MySQL全文检索作为兜底方案，支持中文关键词检索。', 3, 1752673004100);
