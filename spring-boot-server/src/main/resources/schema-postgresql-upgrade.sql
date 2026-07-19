-- ===== XiaoYi PostgreSQL 增量升级脚本（在已运行的容器内执行） =====
-- 执行方式：
--   docker exec -i xiaoyi-postgres psql -U postgres -d xiaoyi_online < schema-postgresql-upgrade.sql

\c xiaoyi_online;

-- ① 删除死表 chat_messages_online（对话记录统一落 MySQL chat_messages）
DROP TABLE IF EXISTS chat_messages_online;

-- ② 补 idx_chunks_doc 索引
CREATE INDEX IF NOT EXISTS idx_chunks_doc ON document_chunks(document_id);

-- ③ 补 documents_online.user_id 索引
CREATE INDEX IF NOT EXISTS idx_docs_online_user ON documents_online(user_id);

-- ④ 校验
\dt
