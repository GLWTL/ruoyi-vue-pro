-- 本地 AI 最小兼容表结构（适用于当前项目的文字对话与 Tool 调用通路）
-- 不包含官方初始化数据；API Key 和模型请在后台配置。
USE `ruoyi-vue-pro`;

SET NAMES utf8mb4;

-- 项目启用了多租户插件，AI 表必须包含 tenant_id。
-- 下面的 ALTER 使用 IF NOT EXISTS，可重复执行。

CREATE TABLE IF NOT EXISTS `ai_api_key` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(128) DEFAULT NULL,
  `api_key` varchar(512) NOT NULL,
  `platform` varchar(64) NOT NULL,
  `url` varchar(512) DEFAULT NULL,
  `status` tinyint NOT NULL DEFAULT 0,
  `creator` varchar(64) DEFAULT NULL, `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updater` varchar(64) DEFAULT NULL, `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` bit(1) NOT NULL DEFAULT b'0',
  PRIMARY KEY (`id`), KEY `idx_api_key_platform` (`platform`), KEY `idx_api_key_deleted` (`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `ai_model` (
  `id` bigint NOT NULL AUTO_INCREMENT, `key_id` bigint DEFAULT NULL,
  `name` varchar(128) NOT NULL, `model` varchar(128) NOT NULL, `platform` varchar(64) NOT NULL,
  `type` int NOT NULL DEFAULT 1, `sort` int NOT NULL DEFAULT 0, `status` tinyint NOT NULL DEFAULT 0,
  `temperature` decimal(5,2) DEFAULT NULL, `max_tokens` int DEFAULT NULL, `max_contexts` int DEFAULT NULL,
  `creator` varchar(64) DEFAULT NULL, `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updater` varchar(64) DEFAULT NULL, `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` bit(1) NOT NULL DEFAULT b'0', PRIMARY KEY (`id`), KEY `idx_model_key` (`key_id`), KEY `idx_model_type_status` (`type`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `ai_tool` (
  `id` bigint NOT NULL AUTO_INCREMENT, `name` varchar(128) NOT NULL, `description` varchar(512) DEFAULT NULL,
  `status` tinyint NOT NULL DEFAULT 0, `creator` varchar(64) DEFAULT NULL, `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updater` varchar(64) DEFAULT NULL, `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` bit(1) NOT NULL DEFAULT b'0', PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `ai_chat_role` (
  `id` bigint NOT NULL AUTO_INCREMENT, `name` varchar(128) NOT NULL, `avatar` varchar(512) DEFAULT NULL,
  `category` varchar(64) DEFAULT NULL, `description` varchar(512) DEFAULT NULL, `system_message` text,
  `user_id` bigint DEFAULT NULL, `model_id` bigint DEFAULT NULL, `knowledge_ids` text, `tool_ids` text,
  `mcp_client_names` text, `public_status` bit(1) NOT NULL DEFAULT b'0', `sort` int NOT NULL DEFAULT 0, `status` tinyint NOT NULL DEFAULT 0,
  `creator` varchar(64) DEFAULT NULL, `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP, `updater` varchar(64) DEFAULT NULL,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP, `deleted` bit(1) NOT NULL DEFAULT b'0', PRIMARY KEY (`id`), KEY `idx_role_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `ai_chat_conversation` (
  `id` bigint NOT NULL AUTO_INCREMENT, `user_id` bigint NOT NULL, `title` varchar(255) DEFAULT NULL, `pinned` bit(1) NOT NULL DEFAULT b'0',
  `pinned_time` datetime DEFAULT NULL, `role_id` bigint DEFAULT NULL, `model_id` bigint DEFAULT NULL, `model` varchar(128) DEFAULT NULL,
  `system_message` text, `temperature` decimal(5,2) DEFAULT NULL, `max_tokens` int DEFAULT NULL, `max_contexts` int DEFAULT NULL,
  `creator` varchar(64) DEFAULT NULL, `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP, `updater` varchar(64) DEFAULT NULL,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP, `deleted` bit(1) NOT NULL DEFAULT b'0', PRIMARY KEY (`id`), KEY `idx_conv_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `ai_chat_message` (
  `id` bigint NOT NULL AUTO_INCREMENT, `conversation_id` bigint NOT NULL, `reply_id` bigint DEFAULT NULL, `type` varchar(32) NOT NULL,
  `user_id` bigint NOT NULL, `role_id` bigint DEFAULT NULL, `model` varchar(128) DEFAULT NULL, `model_id` bigint DEFAULT NULL,
  `content` longtext, `reasoning_content` longtext, `use_context` bit(1) DEFAULT NULL, `segment_ids` text,
  `web_search_pages` text, `attachment_urls` text, `creator` varchar(64) DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP, `updater` varchar(64) DEFAULT NULL, `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` bit(1) NOT NULL DEFAULT b'0', PRIMARY KEY (`id`), KEY `idx_msg_conversation` (`conversation_id`), KEY `idx_msg_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 知识库 RAG 所需的完整基础表。
CREATE TABLE IF NOT EXISTS `ai_knowledge` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(255) NOT NULL,
  `description` varchar(1024) DEFAULT NULL,
  `embedding_model_id` bigint NOT NULL,
  `embedding_model` varchar(255) DEFAULT NULL,
  `top_k` int NOT NULL DEFAULT 3,
  `similarity_threshold` decimal(5,4) NOT NULL DEFAULT 0.5000,
  `status` tinyint NOT NULL DEFAULT 0,
  `creator` varchar(64) DEFAULT NULL, `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updater` varchar(64) DEFAULT NULL, `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` bit(1) NOT NULL DEFAULT b'0',
  PRIMARY KEY (`id`), KEY `idx_knowledge_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `ai_knowledge_document` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `knowledge_id` bigint NOT NULL,
  `name` varchar(255) NOT NULL,
  `url` varchar(2048) DEFAULT NULL,
  `content` longtext,
  `content_length` int NOT NULL DEFAULT 0,
  `tokens` int NOT NULL DEFAULT 0,
  `segment_max_tokens` int NOT NULL DEFAULT 500,
  `retrieval_count` int NOT NULL DEFAULT 0,
  `status` tinyint NOT NULL DEFAULT 0,
  `creator` varchar(64) DEFAULT NULL, `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updater` varchar(64) DEFAULT NULL, `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` bit(1) NOT NULL DEFAULT b'0',
  PRIMARY KEY (`id`), KEY `idx_document_knowledge` (`knowledge_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `ai_knowledge_segment` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `knowledge_id` bigint NOT NULL,
  `document_id` bigint NOT NULL,
  `content` longtext,
  `content_length` int NOT NULL DEFAULT 0,
  `vector_id` varchar(255) NOT NULL DEFAULT '',
  `tokens` int NOT NULL DEFAULT 0,
  `retrieval_count` int NOT NULL DEFAULT 0,
  `status` tinyint NOT NULL DEFAULT 0,
  `creator` varchar(64) DEFAULT NULL, `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updater` varchar(64) DEFAULT NULL, `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` bit(1) NOT NULL DEFAULT b'0',
  PRIMARY KEY (`id`), KEY `idx_segment_knowledge` (`knowledge_id`), KEY `idx_segment_document` (`document_id`),
  KEY `idx_segment_vector` (`vector_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 其它 AI 页面启动时会检查这些表；先建立兼容空表，后续启用对应功能时再扩展。
CREATE TABLE IF NOT EXISTS `ai_image` LIKE `ai_chat_message`;
CREATE TABLE IF NOT EXISTS `ai_music` LIKE `ai_chat_message`;
CREATE TABLE IF NOT EXISTS `ai_mind_map` LIKE `ai_chat_message`;
CREATE TABLE IF NOT EXISTS `ai_workflow` LIKE `ai_chat_message`;
CREATE TABLE IF NOT EXISTS `ai_write` LIKE `ai_chat_message`;

ALTER TABLE `ai_api_key` ADD COLUMN `tenant_id` bigint NOT NULL DEFAULT 1 AFTER `id`;
ALTER TABLE `ai_model` ADD COLUMN `tenant_id` bigint NOT NULL DEFAULT 1 AFTER `id`;
ALTER TABLE `ai_tool` ADD COLUMN `tenant_id` bigint NOT NULL DEFAULT 1 AFTER `id`;
ALTER TABLE `ai_chat_role` ADD COLUMN `tenant_id` bigint NOT NULL DEFAULT 1 AFTER `id`;
ALTER TABLE `ai_chat_conversation` ADD COLUMN `tenant_id` bigint NOT NULL DEFAULT 1 AFTER `id`;
ALTER TABLE `ai_chat_message` ADD COLUMN `tenant_id` bigint NOT NULL DEFAULT 1 AFTER `id`;
ALTER TABLE `ai_image` ADD COLUMN `tenant_id` bigint NOT NULL DEFAULT 1 AFTER `id`;
ALTER TABLE `ai_music` ADD COLUMN `tenant_id` bigint NOT NULL DEFAULT 1 AFTER `id`;
ALTER TABLE `ai_knowledge` ADD COLUMN `tenant_id` bigint NOT NULL DEFAULT 1 AFTER `id`;
ALTER TABLE `ai_knowledge_document` ADD COLUMN `tenant_id` bigint NOT NULL DEFAULT 1 AFTER `id`;
ALTER TABLE `ai_knowledge_segment` ADD COLUMN `tenant_id` bigint NOT NULL DEFAULT 1 AFTER `id`;
ALTER TABLE `ai_mind_map` ADD COLUMN `tenant_id` bigint NOT NULL DEFAULT 1 AFTER `id`;
ALTER TABLE `ai_workflow` ADD COLUMN `tenant_id` bigint NOT NULL DEFAULT 1 AFTER `id`;
ALTER TABLE `ai_write` ADD COLUMN `tenant_id` bigint NOT NULL DEFAULT 1 AFTER `id`;
