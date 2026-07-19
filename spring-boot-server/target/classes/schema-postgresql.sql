-- ===== XiaoYi PostgreSQL Schema (Online Mode + RAG) =====
CREATE DATABASE xiaoyi_online;

\c xiaoyi_online;

-- 开启向量扩展
CREATE EXTENSION IF NOT EXISTS vector;

-- 向量文档分片表（核心RAG向量存储）
CREATE TABLE IF NOT EXISTS document_chunks (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    document_id BIGINT NOT NULL,
    chunk_index INT NOT NULL,
    content TEXT NOT NULL,
    embedding vector(1536),
    metadata JSONB DEFAULT '{}',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_chunks_user ON document_chunks(user_id);
CREATE INDEX idx_chunks_embedding ON document_chunks USING ivfflat (embedding vector_cosine_ops) WITH (lists = 100);

-- 在线对话记录表（RAG引用sources存储匹配的分片id）
CREATE TABLE IF NOT EXISTS chat_messages_online (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    session_id VARCHAR(64) NOT NULL,
    role VARCHAR(10) NOT NULL CHECK (role IN ('user', 'assistant')),
    content TEXT NOT NULL,
    sources JSONB DEFAULT '[]',
    timestamp BIGINT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_online_chat_user ON chat_messages_online(user_id, session_id);

-- 文档总表，关联MySQL documents主键mysql_doc_id
CREATE TABLE IF NOT EXISTS documents_online (
    id BIGSERIAL PRIMARY KEY,
    mysql_doc_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    title VARCHAR(500) NOT NULL,
    total_chunks INT DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_docs_online_user ON documents_online(user_id);

-- ====================== 测试插入数据 ======================
-- 1. 插入在线文档主记录（对应MySQL xiaoyi_offline.documents id=1）
INSERT INTO documents_online (mysql_doc_id, user_id, title, total_chunks)
VALUES (1, 1, 'RAG智能体完整实现流程', 2);

-- 2. 插入向量分片（重点：embedding填1536维浮点数组，这里用模拟向量演示语法）
-- 模拟1536维向量：仅测试语法，真实场景由Embedding接口生成
INSERT INTO document_chunks (user_id, document_id, chunk_index, content, embedding, metadata)
VALUES
(
    1,
    1,
    0,
    'RAG检索增强生成分为4阶段：1.文档加载与文本分片；2.Embedding向量化存入PG向量库；3.用户提问向量化相似度匹配知识库；4.检索结果拼接上下文送入大模型生成回答。',
    ('[' || array_to_string(array_fill(0.01, ARRAY[1536]), ',') || ']')::vector(1536),
    '{"source":"RAG智能体完整实现流程","category":"AI智能体开发"}'::JSONB
),
(
    1,
    1,
    1,
    '本项目使用pgvector做向量存储，MySQL存储原始文档，Redis缓存高频问答。向量维度1536适配OpenAI Embedding，相似度阈值0.7过滤无关文档。',
    ('[' || array_to_string(array_fill(0.02, ARRAY[1536]), ',') || ']')::vector(1536),
    '{"source":"RAG智能体完整实现流程","category":"AI智能体开发"}'::JSONB
);

-- 3. 插入在线对话记录，sources存储匹配到的分片id数组
INSERT INTO chat_messages_online (user_id, session_id, role, content, sources, timestamp)
VALUES
(
    1,
    'session_agent_dev_001',
    'user',
    '这个项目RAG的完整流程是什么？',
    '[1,2]'::JSONB,
    1752672000000
),
(
    1,
    'session_agent_dev_001',
    'assistant',
    'RAG分为文档分片、向量化入库、相似度检索、上下文生成四步，向量存在pgvector，原始文本存在MySQL。',
    '[1,2]'::JSONB,
    1752672003200
);