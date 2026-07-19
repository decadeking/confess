-- ===== XiaoYi MySQL 增量升级脚本（在已运行的容器内执行） =====
-- 适用于：容器已用旧 schema 初始化过、有数据，不想重建库的场景
-- 执行方式见 README，或直接：
--   docker exec -i xiaoyi-mysql mysql -uroot -pxiaoyi_mysql_2024 xiaoyi_offline < schema-mysql-upgrade.sql

USE xiaoyi_offline;

-- ① 旧对话表 chat_messages_offline → chat_messages
-- 若 chat_messages 不存在，直接 RENAME；若已存在（新部署），跳过
SET @old_exists := (SELECT COUNT(*) FROM information_schema.tables
                    WHERE table_schema = DATABASE() AND table_name = 'chat_messages_offline');
SET @new_exists := (SELECT COUNT(*) FROM information_schema.tables
                    WHERE table_schema = DATABASE() AND table_name = 'chat_messages');

-- 情况A：旧表存在、新表不存在 → 重命名
SET @sql := IF(@old_exists = 1 AND @new_exists = 0,
               'RENAME TABLE chat_messages_offline TO chat_messages',
               'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ② chat_messages 加新字段（mode / is_rag / sources），IF NOT EXISTS 语义用 information_schema 判断
-- mode
SET @col := (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE() AND table_name = 'chat_messages' AND column_name = 'mode');
SET @sql := IF(@col = 0,
               'ALTER TABLE chat_messages ADD COLUMN mode VARCHAR(10) NOT NULL DEFAULT ''offline'' AFTER content',
               'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- is_rag
SET @col := (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE() AND table_name = 'chat_messages' AND column_name = 'is_rag');
SET @sql := IF(@col = 0,
               'ALTER TABLE chat_messages ADD COLUMN is_rag TINYINT NOT NULL DEFAULT 0 AFTER mode',
               'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- sources (JSON)
SET @col := (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE() AND table_name = 'chat_messages' AND column_name = 'sources');
SET @sql := IF(@col = 0,
               'ALTER TABLE chat_messages ADD COLUMN sources JSON NULL DEFAULT NULL AFTER is_rag',
               'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- mode 索引
SET @idx := (SELECT COUNT(*) FROM information_schema.statistics
             WHERE table_schema = DATABASE() AND table_name = 'chat_messages' AND index_name = 'idx_mode');
SET @sql := IF(@idx = 0,
               'ALTER TABLE chat_messages ADD INDEX idx_mode (mode)',
               'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ③ documents 加 vectorized / chunk_count / embedded_at
-- vectorized
SET @col := (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE() AND table_name = 'documents' AND column_name = 'vectorized');
SET @sql := IF(@col = 0,
               'ALTER TABLE documents ADD COLUMN vectorized TINYINT NOT NULL DEFAULT 0 AFTER source_type',
               'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- chunk_count
SET @col := (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE() AND table_name = 'documents' AND column_name = 'chunk_count');
SET @sql := IF(@col = 0,
               'ALTER TABLE documents ADD COLUMN chunk_count INT NOT NULL DEFAULT 0 AFTER vectorized',
               'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- embedded_at
SET @col := (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE() AND table_name = 'documents' AND column_name = 'embedded_at');
SET @sql := IF(@col = 0,
               'ALTER TABLE documents ADD COLUMN embedded_at DATETIME NULL DEFAULT NULL AFTER chunk_count',
               'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- vectorized 索引
SET @idx := (SELECT COUNT(*) FROM information_schema.statistics
             WHERE table_schema = DATABASE() AND table_name = 'documents' AND index_name = 'idx_vectorized');
SET @sql := IF(@idx = 0,
               'ALTER TABLE documents ADD INDEX idx_vectorized (vectorized)',
               'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ④ user_settings 表若无则按新结构创建（幂等）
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

-- ⑤ 校验
SELECT 'chat_messages columns:' AS info;
SHOW COLUMNS FROM chat_messages;
SELECT 'documents columns:' AS info;
SHOW COLUMNS FROM documents;
