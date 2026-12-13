-- 本地 RAG 表结构升级脚本。
-- 适用于曾执行 ai-local-minimal.sql 的数据库；可重复执行，不删除既有数据。
USE `ruoyi-vue-pro`;

DELIMITER $$

DROP PROCEDURE IF EXISTS `add_ai_rag_column_if_missing`$$
CREATE PROCEDURE `add_ai_rag_column_if_missing`(
    IN p_table_name VARCHAR(64),
    IN p_column_name VARCHAR(64),
    IN p_column_definition TEXT
)
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = p_table_name
          AND COLUMN_NAME = p_column_name
    ) THEN
        SET @ai_rag_sql = CONCAT(
            'ALTER TABLE `', p_table_name, '` ADD COLUMN `', p_column_name, '` ', p_column_definition
        );
        PREPARE ai_rag_statement FROM @ai_rag_sql;
        EXECUTE ai_rag_statement;
        DEALLOCATE PREPARE ai_rag_statement;
    END IF;
END$$

DROP PROCEDURE IF EXISTS `modify_ai_rag_column_if_exists`$$
CREATE PROCEDURE `modify_ai_rag_column_if_exists`(
    IN p_table_name VARCHAR(64),
    IN p_column_name VARCHAR(64),
    IN p_column_definition TEXT
)
BEGIN
    IF EXISTS (
        SELECT 1
        FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = p_table_name
          AND COLUMN_NAME = p_column_name
    ) THEN
        SET @ai_rag_sql = CONCAT(
            'ALTER TABLE `', p_table_name, '` MODIFY COLUMN `', p_column_name, '` ', p_column_definition
        );
        PREPARE ai_rag_statement FROM @ai_rag_sql;
        EXECUTE ai_rag_statement;
        DEALLOCATE PREPARE ai_rag_statement;
    END IF;
END$$

DELIMITER ;

-- 知识库：名称、向量模型和检索参数。
CALL add_ai_rag_column_if_missing('ai_knowledge', 'name', "varchar(255) NOT NULL DEFAULT ''");
CALL add_ai_rag_column_if_missing('ai_knowledge', 'description', 'varchar(1024) DEFAULT NULL');
CALL add_ai_rag_column_if_missing('ai_knowledge', 'embedding_model_id', 'bigint NOT NULL DEFAULT 0');
CALL add_ai_rag_column_if_missing('ai_knowledge', 'embedding_model', 'varchar(255) DEFAULT NULL');
CALL add_ai_rag_column_if_missing('ai_knowledge', 'top_k', 'int NOT NULL DEFAULT 3');
CALL add_ai_rag_column_if_missing('ai_knowledge', 'similarity_threshold', 'decimal(5,4) NOT NULL DEFAULT 0.5000');
CALL add_ai_rag_column_if_missing('ai_knowledge', 'status', 'tinyint NOT NULL DEFAULT 0');

-- 文档：原文和切分设置。
CALL add_ai_rag_column_if_missing('ai_knowledge_document', 'knowledge_id', 'bigint NOT NULL DEFAULT 0');
CALL add_ai_rag_column_if_missing('ai_knowledge_document', 'name', "varchar(255) NOT NULL DEFAULT ''");
CALL add_ai_rag_column_if_missing('ai_knowledge_document', 'url', 'varchar(2048) DEFAULT NULL');
CALL add_ai_rag_column_if_missing('ai_knowledge_document', 'content_length', 'int NOT NULL DEFAULT 0');
CALL add_ai_rag_column_if_missing('ai_knowledge_document', 'tokens', 'int NOT NULL DEFAULT 0');
CALL add_ai_rag_column_if_missing('ai_knowledge_document', 'segment_max_tokens', 'int NOT NULL DEFAULT 500');
CALL add_ai_rag_column_if_missing('ai_knowledge_document', 'retrieval_count', 'int NOT NULL DEFAULT 0');
CALL add_ai_rag_column_if_missing('ai_knowledge_document', 'status', 'tinyint NOT NULL DEFAULT 0');

-- 分段：原文分片与向量库记录 ID。
CALL add_ai_rag_column_if_missing('ai_knowledge_segment', 'knowledge_id', 'bigint NOT NULL DEFAULT 0');
CALL add_ai_rag_column_if_missing('ai_knowledge_segment', 'document_id', 'bigint NOT NULL DEFAULT 0');
CALL add_ai_rag_column_if_missing('ai_knowledge_segment', 'content_length', 'int NOT NULL DEFAULT 0');
CALL add_ai_rag_column_if_missing('ai_knowledge_segment', 'vector_id', "varchar(255) NOT NULL DEFAULT ''");
CALL add_ai_rag_column_if_missing('ai_knowledge_segment', 'tokens', 'int NOT NULL DEFAULT 0');
CALL add_ai_rag_column_if_missing('ai_knowledge_segment', 'retrieval_count', 'int NOT NULL DEFAULT 0');
CALL add_ai_rag_column_if_missing('ai_knowledge_segment', 'status', 'tinyint NOT NULL DEFAULT 0');

-- 旧的精简脚本曾使用 ai_chat_message 复制这些表，以下字段不是 RAG 数据，必须允许为空。
CALL modify_ai_rag_column_if_exists('ai_knowledge', 'conversation_id', 'bigint NULL DEFAULT NULL');
CALL modify_ai_rag_column_if_exists('ai_knowledge', 'type', 'varchar(32) NULL DEFAULT NULL');
CALL modify_ai_rag_column_if_exists('ai_knowledge', 'user_id', 'bigint NULL DEFAULT NULL');
CALL modify_ai_rag_column_if_exists('ai_knowledge_document', 'conversation_id', 'bigint NULL DEFAULT NULL');
CALL modify_ai_rag_column_if_exists('ai_knowledge_document', 'type', 'varchar(32) NULL DEFAULT NULL');
CALL modify_ai_rag_column_if_exists('ai_knowledge_document', 'user_id', 'bigint NULL DEFAULT NULL');
CALL modify_ai_rag_column_if_exists('ai_knowledge_segment', 'conversation_id', 'bigint NULL DEFAULT NULL');
CALL modify_ai_rag_column_if_exists('ai_knowledge_segment', 'type', 'varchar(32) NULL DEFAULT NULL');
CALL modify_ai_rag_column_if_exists('ai_knowledge_segment', 'user_id', 'bigint NULL DEFAULT NULL');

DROP PROCEDURE `add_ai_rag_column_if_missing`;
DROP PROCEDURE `modify_ai_rag_column_if_exists`;
