CREATE TABLE IF NOT EXISTS langchain_conversation (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    title VARCHAR(64) NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    KEY idx_langchain_owner (tenant_id, user_id, updated_at, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS langchain_chat_turn (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    conversation_id BIGINT NOT NULL,
    question LONGTEXT NOT NULL,
    answer LONGTEXT NOT NULL,
    KEY idx_langchain_conversation_turn (conversation_id, id),
    CONSTRAINT fk_langchain_turn_conversation
        FOREIGN KEY (conversation_id) REFERENCES langchain_conversation (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS langchain_chat_attachment (
    turn_id BIGINT NOT NULL,
    position TINYINT UNSIGNED NOT NULL,
    content_type VARCHAR(32) NOT NULL,
    content MEDIUMBLOB NOT NULL,
    PRIMARY KEY (turn_id, position),
    CONSTRAINT fk_langchain_attachment_turn
        FOREIGN KEY (turn_id) REFERENCES langchain_chat_turn (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
