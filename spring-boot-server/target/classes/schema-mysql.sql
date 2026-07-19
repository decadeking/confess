-- ===== XiaoYi MySQL Schema (Offline + Online 统一持久化) =====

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

-- 学习文档表（离线结构化知识库 + 向量化状态字段）
CREATE TABLE IF NOT EXISTS documents (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(500) NOT NULL,
    content LONGTEXT NOT NULL,
    category VARCHAR(100),
    tags VARCHAR(500),
    source_type VARCHAR(50) DEFAULT 'manual',
    -- 向量化状态：0=未向量化 1=成功 2=失败
    vectorized TINYINT NOT NULL DEFAULT 0,
    chunk_count INT NOT NULL DEFAULT 0,
    embedded_at DATETIME NULL DEFAULT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user_id (user_id),
    INDEX idx_category (category),
    INDEX idx_vectorized (vectorized),
    FULLTEXT INDEX ft_doc_content (title, content, tags),
    CONSTRAINT fk_documents_user FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 对话记录表（统一在线/离线，表名 chat_messages）
CREATE TABLE IF NOT EXISTS chat_messages (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    session_id VARCHAR(64) NOT NULL,
    role ENUM('user', 'assistant') NOT NULL,
    content TEXT NOT NULL,
    -- 模式：online=在线（含 RAG / 直聊） / offline=断网兜底
    mode VARCHAR(10) NOT NULL DEFAULT 'offline',
    -- 是否经过 RAG 检索：0=否 1=是
    is_rag TINYINT NOT NULL DEFAULT 0,
    -- RAG 命中的来源分片（JSON 数组：[{doc_id,title,snippet,score}]）
    sources JSON NULL DEFAULT NULL,
    matched_doc_id BIGINT,
    timestamp BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user_session (user_id, session_id),
    INDEX idx_timestamp (timestamp),
    INDEX idx_mode (mode),
    CONSTRAINT fk_chat_user FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 用户设置表（API Key / 模型选择 / RAG 参数）
CREATE TABLE IF NOT EXISTS user_settings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    llm_api_key VARCHAR(255),
    llm_base_url VARCHAR(255),
    chat_model VARCHAR(100),
    embedding_model VARCHAR(100),
    rag_top_k INT DEFAULT 5,
    temperature DOUBLE DEFAULT 0.3,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_settings_user FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- ===== 测试数据 =====
INSERT INTO users (username, password, nickname)
VALUES
('decade', '$2a$10$Z8H4wO5X9yR7cF2dE3aB6e0gH1jK2lM3nO4pQ5rS6tU7vW8xY9z', '智能体开发调试账号'),
('test_user01', '$2a$10$A7B6C5D4E3F2G1H0I9J8K7L6M5N4O3P2Q1R0S9T8U7V6W5X4Y3Z', '知识库测试用户');

-- Agent 开发相关笔记
INSERT INTO notes (user_id, title, content)
VALUES
(1, 'FastAPI Agent开发调试笔记', '1. RAG检索逻辑：先PG向量匹配，再MySQL全文检索兜底；\n2. Redis存储会话短期记忆，过期时间30分钟；\n3. 向量分片阈值：单文档超过2000字符自动拆分；\n4. 前端代理/api转发后端8000端口'),
(1, 'Pgvector向量库部署踩坑', 'Docker镜像pgvector/pgvector:pg16，必须执行CREATE EXTENSION vector；\n向量维度1536适配OpenAI Embedding；\n相似度阈值0.7过滤无关知识库文档'),
(2, '个人学习笔记-SpringBoot后端', '用户鉴权JWT，有效期2小时；文档分页查询每页10条，支持分类、标签筛选');

-- 结构化知识库文档（向量状态默认 0=未向量化）
INSERT INTO documents (user_id, title, content, category, tags, source_type, vectorized)
VALUES
(
    1,
    'RAG智能体完整实现流程',
    'RAG检索增强生成分为4阶段：1.文档加载与文本分片；2.Embedding向量化存入PG向量库；3.用户提问向量化相似度匹配知识库；4.检索结果拼接上下文送入大模型生成回答。本项目使用pgvector做向量存储，MySQL存储原始文档，Redis缓存高频问答。',
    'AI智能体开发',
    'RAG,FastAPI,向量检索,pgvector',
    'manual',
    0
),
(
    1,
    'XiaoYi Agent会话上下文管理规范',
    '单session最多保留10轮对话上下文，超过自动截断最早记录；对话缓存存入Redis Key=session_id，TTL=1800s；每次回答记录匹配到的知识库文档ID，用于溯源展示；对话持久化存入chat_messages表。',
    '会话记忆模块',
    '上下文,Redis,对话持久化,session',
    'manual',
    0
),
(
    2,
    'MySQL全文检索使用指南',
    'MySQL FULLTEXT索引支持标题、内容多字段联合检索，MATCH AGAINST实现关键词模糊匹配；适用于向量检索无匹配结果时兜底检索知识库文档；支持中文utf8mb4字符集。',
    '数据库使用',
    'mysql,全文检索,知识库兜底',
    'import',
    0
);

-- 对话记录（含 sources 溯源 JSON）
INSERT INTO chat_messages (user_id, session_id, role, content, mode, is_rag, sources, matched_doc_id, timestamp)
VALUES
-- 会话1：dev_agent 调试 RAG
(1, 'session_agent_dev_001', 'user', '这个项目的RAG流程是怎么实现的？', 'online', 0, NULL, NULL, 1752672000000),
(1, 'session_agent_dev_001', 'assistant',
 '本项目RAG分为四步：1.文档分片；2.向量入库pgvector；3.提问相似度匹配知识库；4.上下文拼接给大模型生成答案，向量库存储向量，MySQL保存原始文档。',
 'online', 1,
 JSON_ARRAY(
   JSON_OBJECT('doc_id', '1', 'title', 'RAG智能体完整实现流程', 'snippet', 'RAG检索增强生成分为4阶段...', 'score', 0.8721)
 ),
 1, 1752672003200),
(1, 'session_agent_dev_001', 'user', '会话上下文存在哪里，怎么持久化？', 'online', 0, NULL, NULL, 1752672010100),
(1, 'session_agent_dev_001', 'assistant',
 '短期上下文存入Redis，30分钟过期；所有对话记录会持久化到chat_messages表，单会话最多保留10轮对话避免上下文过长。',
 'online', 1,
 JSON_ARRAY(
   JSON_OBJECT('doc_id', '2', 'title', 'XiaoYi Agent会话上下文管理规范', 'snippet', '单session最多保留10轮对话...', 'score', 0.8431)
 ),
 2, 1752672013500),
-- 会话2：普通用户知识库提问
(2, 'session_user_test_001', 'user', 'MySQL全文检索可以用来检索知识库吗？', 'online', 0, NULL, NULL, 1752673000000),
(2, 'session_user_test_001', 'assistant',
 '可以，项目中给documents表建立了全文索引，当向量检索匹配度不足时，会使用MySQL全文检索作为兜底方案，支持中文关键词检索。',
 'offline', 0, NULL, 3, 1752673004100);
