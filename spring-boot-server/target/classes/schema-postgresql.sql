-- ===== XiaoYi PostgreSQL Schema (Online Mode + RAG) =====
-- 仅保留 pgvector 必需的向量存储表，对话记录统一落 MySQL chat_messages 表

CREATE DATABASE xiaoyi_online;

\c xiaoyi_online;

-- 开启向量扩展
CREATE EXTENSION IF NOT EXISTS vector;

-- 向量文档分片表（核心 RAG 向量存储）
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

CREATE INDEX IF NOT EXISTS idx_chunks_user ON document_chunks(user_id);
CREATE INDEX IF NOT EXISTS idx_chunks_embedding ON document_chunks USING ivfflat (embedding vector_cosine_ops) WITH (lists = 100);
CREATE INDEX IF NOT EXISTS idx_chunks_doc ON document_chunks(document_id);

-- 文档总表，关联 MySQL documents 主键 mysql_doc_id
CREATE TABLE IF NOT EXISTS documents_online (
    id BIGSERIAL PRIMARY KEY,
    mysql_doc_id BIGINT NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    title VARCHAR(500) NOT NULL,
    total_chunks INT DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_docs_online_user ON documents_online(user_id);

-- ====================== 测试数据 ======================
-- 1. 文档主记录（对应 MySQL xiaoyi_offline.documents id=1）
INSERT INTO documents_online (mysql_doc_id, user_id, title, total_chunks)
VALUES (1, 1, 'RAG智能体完整实现流程', 2)
ON CONFLICT (mysql_doc_id) DO NOTHING;

-- 2. 向量分片（真实场景由 FastAPI Embedding 接口生成；此处用模拟向量演示语法）
INSERT INTO document_chunks (user_id, document_id, chunk_index, content, embedding, metadata)
VALUES
(
    1, 1, 0,
    'RAG检索增强生成分为4阶段：1.文档加载与文本分片；2.Embedding向量化存入PG向量库；3.用户提问向量化相似度匹配知识库；4.检索结果拼接上下文送入大模型生成回答。',
    ('[' || array_to_string(array_fill(0.01, ARRAY[1536]), ',') || ']')::vector(1536),
    '{"source":"RAG智能体完整实现流程","category":"AI智能体开发"}'::JSONB
),
(
    1, 1, 1,
    '本项目使用pgvector做向量存储，MySQL存储原始文档，Redis缓存高频问答。向量维度1536适配OpenAI Embedding，相似度阈值0.7过滤无关文档。',
    ('[' || array_to_string(array_fill(0.02, ARRAY[1536]), ',') || ']')::vector(1536),
    '{"source":"RAG智能体完整实现流程","category":"AI智能体开发"}'::JSONB
)
ON CONFLICT DO NOTHING;

-- 注：对话记录不再入 PG，统一持久化到 MySQL chat_messages 表（含 sources JSON 字段）
