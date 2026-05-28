-- ============================================================
-- SmartCache Cloud Platform - Database Initialization Script
-- ============================================================
-- This script runs automatically when the PostgreSQL container
-- starts for the first time via docker-entrypoint-initdb.d.
-- ============================================================

-- Enable required extensions
CREATE EXTENSION IF NOT EXISTS vector;
CREATE EXTENSION IF NOT EXISTS pg_trgm;
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- ============================================================
-- Create Databases for Each Service
-- ============================================================

-- Note: The main database (sc_platform) is created by POSTGRES_DB env var.
-- We create additional databases for service isolation.

CREATE DATABASE sc_admin;
CREATE DATABASE sc_model;
CREATE DATABASE sc_agent;
CREATE DATABASE sc_knowledge;
CREATE DATABASE sc_knowledge_vector;
CREATE DATABASE sc_channel;
CREATE DATABASE sc_forecast;

-- ============================================================
-- SC_ADMIN_SERVICE - Admin/Management Database
-- ============================================================

\c sc_admin;

-- Users table
CREATE TABLE IF NOT EXISTS t_user (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(64) NOT NULL UNIQUE,
    password VARCHAR(256) NOT NULL,
    nickname VARCHAR(64),
    email VARCHAR(128),
    phone VARCHAR(32),
    avatar VARCHAR(512),
    status SMALLINT NOT NULL DEFAULT 1 COMMENT '0=disabled, 1=enabled',
    role VARCHAR(32) NOT NULL DEFAULT 'user' COMMENT 'admin, user, viewer',
    last_login_time TIMESTAMP,
    last_login_ip VARCHAR(64),
    created_by VARCHAR(64),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted SMALLINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_user_username ON t_user(username);
CREATE INDEX idx_user_status ON t_user(status);
CREATE INDEX idx_user_deleted ON t_user(deleted);

-- Roles table
CREATE TABLE IF NOT EXISTS t_role (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(64) NOT NULL UNIQUE,
    code VARCHAR(64) NOT NULL UNIQUE,
    description VARCHAR(256),
    status SMALLINT NOT NULL DEFAULT 1,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted SMALLINT NOT NULL DEFAULT 0
);

-- Permissions table
CREATE TABLE IF NOT EXISTS t_permission (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(64) NOT NULL,
    code VARCHAR(128) NOT NULL UNIQUE,
    type VARCHAR(32) NOT NULL DEFAULT 'menu' COMMENT 'menu, button, api',
    parent_id BIGINT DEFAULT 0,
    path VARCHAR(256),
    icon VARCHAR(128),
    sort_order INT NOT NULL DEFAULT 0,
    status SMALLINT NOT NULL DEFAULT 1,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted SMALLINT NOT NULL DEFAULT 0
);

-- Role-Permission mapping
CREATE TABLE IF NOT EXISTS t_role_permission (
    id BIGSERIAL PRIMARY KEY,
    role_id BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(role_id, permission_id)
);

-- User-Role mapping
CREATE TABLE IF NOT EXISTS t_user_role (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(user_id, role_id)
);

-- System configuration
CREATE TABLE IF NOT EXISTS t_sys_config (
    id BIGSERIAL PRIMARY KEY,
    config_key VARCHAR(128) NOT NULL UNIQUE,
    config_value TEXT,
    config_type VARCHAR(32) DEFAULT 'string',
    description VARCHAR(256),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted SMALLINT NOT NULL DEFAULT 0
);

-- Audit log
CREATE TABLE IF NOT EXISTS t_audit_log (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT,
    username VARCHAR(64),
    operation VARCHAR(64),
    method VARCHAR(256),
    request_url VARCHAR(512),
    request_params TEXT,
    response_data TEXT,
    ip VARCHAR(64),
    duration_ms BIGINT,
    status SMALLINT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_audit_log_user_id ON t_audit_log(user_id);
CREATE INDEX idx_audit_log_created_at ON t_audit_log(created_at);

-- ============================================================
-- SC_MODEL_SERVICE - Model Management Database
-- ============================================================

\c sc_model;

-- Model providers
CREATE TABLE IF NOT EXISTS t_model_provider (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    code VARCHAR(64) NOT NULL UNIQUE,
    type VARCHAR(32) NOT NULL COMMENT 'openai, deepseek, tongyi, ollama, custom',
    base_url VARCHAR(512),
    api_key_encrypted VARCHAR(1024),
    status SMALLINT NOT NULL DEFAULT 1,
    config_json TEXT COMMENT 'Provider-specific configuration as JSON',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted SMALLINT NOT NULL DEFAULT 0
);

-- Models
CREATE TABLE IF NOT EXISTS t_model (
    id BIGSERIAL PRIMARY KEY,
    provider_id BIGINT NOT NULL,
    name VARCHAR(128) NOT NULL,
    code VARCHAR(128) NOT NULL,
    display_name VARCHAR(256),
    model_type VARCHAR(32) NOT NULL COMMENT 'chat, embedding, completion, image',
    max_tokens INT DEFAULT 4096,
    supports_streaming BOOLEAN DEFAULT true,
    supports_function_call BOOLEAN DEFAULT false,
    price_input DECIMAL(12,6) DEFAULT 0,
    price_output DECIMAL(12,6) DEFAULT 0,
    status SMALLINT NOT NULL DEFAULT 1,
    config_json TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted SMALLINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_model_provider_id ON t_model(provider_id);
CREATE INDEX idx_model_type ON t_model(model_type);

-- API call logs
CREATE TABLE IF NOT EXISTS t_model_api_log (
    id BIGSERIAL PRIMARY KEY,
    model_id BIGINT,
    model_code VARCHAR(128),
    provider_code VARCHAR(64),
    user_id BIGINT,
    request_type VARCHAR(32),
    input_tokens INT DEFAULT 0,
    output_tokens INT DEFAULT 0,
    total_tokens INT DEFAULT 0,
    duration_ms BIGINT DEFAULT 0,
    status SMALLINT COMMENT '0=failed, 1=success',
    error_message TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_api_log_model_id ON t_model_api_log(model_id);
CREATE INDEX idx_api_log_created_at ON t_model_api_log(created_at);
CREATE INDEX idx_api_log_user_id ON t_model_api_log(user_id);

-- ============================================================
-- SC_AGENT_SERVICE - Agent Runtime Database
-- ============================================================

\c sc_agent;

-- Agents
CREATE TABLE IF NOT EXISTS t_agent (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    description TEXT,
    agent_type VARCHAR(32) NOT NULL DEFAULT 'react' COMMENT 'react, function_call, custom',
    system_prompt TEXT,
    model_code VARCHAR(128),
    max_iterations INT DEFAULT 15,
    temperature DECIMAL(3,2) DEFAULT 0.70,
    max_tokens INT DEFAULT 4096,
    status SMALLINT NOT NULL DEFAULT 1,
    config_json TEXT COMMENT 'Additional agent configuration',
    created_by BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted SMALLINT NOT NULL DEFAULT 0
);

-- Agent tools
CREATE TABLE IF NOT EXISTS t_agent_tool (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    code VARCHAR(64) NOT NULL UNIQUE,
    description TEXT,
    tool_type VARCHAR(32) NOT NULL COMMENT 'api, code, database, file, web_search',
    config_json TEXT COMMENT 'Tool configuration as JSON',
    status SMALLINT NOT NULL DEFAULT 1,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted SMALLINT NOT NULL DEFAULT 0
);

-- Agent-Tool mapping
CREATE TABLE IF NOT EXISTS t_agent_tool_mapping (
    id BIGSERIAL PRIMARY KEY,
    agent_id BIGINT NOT NULL,
    tool_id BIGINT NOT NULL,
    sort_order INT DEFAULT 0,
    config_override TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(agent_id, tool_id)
);

-- Conversation sessions
CREATE TABLE IF NOT EXISTS t_conversation (
    id BIGSERIAL PRIMARY KEY,
    agent_id BIGINT NOT NULL,
    user_id BIGINT,
    title VARCHAR(256),
    status VARCHAR(32) DEFAULT 'active' COMMENT 'active, closed, archived',
    total_tokens INT DEFAULT 0,
    message_count INT DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted SMALLINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_conversation_agent_id ON t_conversation(agent_id);
CREATE INDEX idx_conversation_user_id ON t_conversation(user_id);

-- Messages
CREATE TABLE IF NOT EXISTS t_message (
    id BIGSERIAL PRIMARY KEY,
    conversation_id BIGINT NOT NULL,
    role VARCHAR(32) NOT NULL COMMENT 'user, assistant, system, tool',
    content TEXT,
    tool_call_id VARCHAR(128),
    tool_call_json TEXT,
    tokens INT DEFAULT 0,
    duration_ms BIGINT DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_message_conversation_id ON t_message(conversation_id);
CREATE INDEX idx_message_created_at ON t_message(created_at);

-- ============================================================
-- SC_KNOWLEDGE_SERVICE - Knowledge Base Database (Metadata)
-- ============================================================

\c sc_knowledge;

-- Knowledge bases
CREATE TABLE IF NOT EXISTS t_knowledge_base (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    description TEXT,
    embedding_model VARCHAR(128) DEFAULT 'text-embedding-3-small',
    chunk_size INT DEFAULT 512,
    chunk_overlap INT DEFAULT 64,
    document_count INT DEFAULT 0,
    chunk_count INT DEFAULT 0,
    status SMALLINT NOT NULL DEFAULT 1,
    config_json TEXT,
    created_by BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted SMALLINT NOT NULL DEFAULT 0
);

-- Documents
CREATE TABLE IF NOT EXISTS t_document (
    id BIGSERIAL PRIMARY KEY,
    knowledge_base_id BIGINT NOT NULL,
    name VARCHAR(256) NOT NULL,
    file_path VARCHAR(1024),
    file_type VARCHAR(32) COMMENT 'pdf, docx, txt, md, html, csv',
    file_size BIGINT DEFAULT 0,
    content_hash VARCHAR(128),
    chunk_count INT DEFAULT 0,
    status VARCHAR(32) DEFAULT 'pending' COMMENT 'pending, processing, completed, failed',
    error_message TEXT,
    created_by BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted SMALLINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_document_kb_id ON t_document(knowledge_base_id);
CREATE INDEX idx_document_status ON t_document(status);

-- Document chunks (metadata - actual vectors in pgvector)
CREATE TABLE IF NOT EXISTS t_document_chunk (
    id BIGSERIAL PRIMARY KEY,
    document_id BIGINT NOT NULL,
    knowledge_base_id BIGINT NOT NULL,
    chunk_index INT NOT NULL,
    content TEXT NOT NULL,
    token_count INT DEFAULT 0,
    embedding_id VARCHAR(128) COMMENT 'Reference to vector in pgvector',
    metadata_json TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_chunk_document_id ON t_document_chunk(document_id);
CREATE INDEX idx_chunk_kb_id ON t_document_chunk(knowledge_base_id);

-- ============================================================
-- SC_KNOWLEDGE_VECTOR - Vector Storage (pgvector)
-- ============================================================

\c sc_knowledge_vector;

-- Enable pgvector (may already be enabled globally)
CREATE EXTENSION IF NOT EXISTS vector;

-- Vector store for embeddings
-- text-embedding-3-small produces 1536-dimension vectors
CREATE TABLE IF NOT EXISTS t_embeddings (
    id BIGSERIAL PRIMARY KEY,
    knowledge_base_id BIGINT NOT NULL,
    document_id BIGINT NOT NULL,
    chunk_id BIGINT NOT NULL,
    content TEXT NOT NULL,
    embedding vector(1536),
    metadata_json TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Create HNSW index for fast approximate nearest neighbor search
-- Using cosine distance for semantic similarity
CREATE INDEX idx_embeddings_hnsw ON t_embeddings
    USING hnsw (embedding vector_cosine_ops)
    WITH (m = 16, ef_construction = 64);

-- Index on knowledge_base_id for filtered searches
CREATE INDEX idx_embeddings_kb_id ON t_embeddings(knowledge_base_id);
CREATE INDEX idx_embeddings_document_id ON t_embeddings(document_id);

-- ============================================================
-- SC_CHANNEL_SERVICE - Channel/Integration Database
-- ============================================================

\c sc_channel;

-- Channels (Feishu, WeChat, etc.)
CREATE TABLE IF NOT EXISTS t_channel (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    channel_type VARCHAR(32) NOT NULL COMMENT 'feishu, wechat, dingtalk, slack, webhook',
    status SMALLINT NOT NULL DEFAULT 1,
    config_json TEXT COMMENT 'Channel-specific configuration',
    agent_id BIGINT COMMENT 'Linked agent for AI responses',
    webhook_url VARCHAR(512),
    created_by BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted SMALLINT NOT NULL DEFAULT 0
);

-- Channel messages
CREATE TABLE IF NOT EXISTS t_channel_message (
    id BIGSERIAL PRIMARY KEY,
    channel_id BIGINT NOT NULL,
    message_id VARCHAR(128) COMMENT 'External message ID',
    direction VARCHAR(16) NOT NULL COMMENT 'inbound, outbound',
    sender_id VARCHAR(128),
    sender_name VARCHAR(128),
    content TEXT,
    message_type VARCHAR(32) DEFAULT 'text' COMMENT 'text, image, file, interactive',
    ai_generated BOOLEAN DEFAULT false,
    status VARCHAR(32) DEFAULT 'received' COMMENT 'received, processing, sent, failed',
    raw_payload TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_channel_msg_channel_id ON t_channel_message(channel_id);
CREATE INDEX idx_channel_msg_created_at ON t_channel_message(created_at);
CREATE INDEX idx_channel_msg_direction ON t_channel_message(direction);

-- Channel configuration (for Feishu app, etc.)
CREATE TABLE IF NOT EXISTS t_channel_config (
    id BIGSERIAL PRIMARY KEY,
    channel_id BIGINT NOT NULL,
    config_key VARCHAR(128) NOT NULL,
    config_value TEXT,
    encrypted BOOLEAN DEFAULT false,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(channel_id, config_key)
);

-- ============================================================
-- SC_FORECAST_SERVICE - Forecast/Analytics Database
-- ============================================================

\c sc_forecast;

-- Forecast projects
CREATE TABLE IF NOT EXISTS t_forecast_project (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    description TEXT,
    data_source VARCHAR(32) COMMENT 'manual, api, database',
    forecast_method VARCHAR(32) DEFAULT 'llm' COMMENT 'llm, statistical, hybrid',
    default_horizon INT DEFAULT 12,
    status SMALLINT NOT NULL DEFAULT 1,
    created_by BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted SMALLINT NOT NULL DEFAULT 0
);

-- Time series data
CREATE TABLE IF NOT EXISTS t_time_series (
    id BIGSERIAL PRIMARY KEY,
    project_id BIGINT NOT NULL,
    series_name VARCHAR(128),
    data_points JSONB NOT NULL COMMENT '[{timestamp, value, label}]',
    metadata_json TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted SMALLINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_ts_project_id ON t_time_series(project_id);

-- Forecast results
CREATE TABLE IF NOT EXISTS t_forecast_result (
    id BIGSERIAL PRIMARY KEY,
    project_id BIGINT NOT NULL,
    series_id BIGINT,
    model_used VARCHAR(128),
    horizon INT NOT NULL,
    predictions JSONB NOT NULL COMMENT '[{timestamp, predicted, lower_bound, upper_bound}]',
    accuracy_metrics JSONB COMMENT '{"mae": x, "rmse": x, "mape": x}',
    prompt_tokens INT DEFAULT 0,
    completion_tokens INT DEFAULT 0,
    duration_ms BIGINT DEFAULT 0,
    status VARCHAR(32) DEFAULT 'completed',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_forecast_project_id ON t_forecast_result(project_id);
CREATE INDEX idx_forecast_created_at ON t_forecast_result(created_at);

-- ============================================================
-- Seed Data - Default Admin User
-- ============================================================

\c sc_admin;

-- Default admin user (password: admin123 - BCrypt encoded)
INSERT INTO t_user (username, password, nickname, email, role, status) VALUES
    ('admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'Administrator', 'admin@smartcache.com', 'admin', 1)
ON CONFLICT (username) DO NOTHING;

-- Default roles
INSERT INTO t_role (name, code, description, status) VALUES
    ('Administrator', 'admin', 'Full system access', 1),
    ('User', 'user', 'Standard user access', 1),
    ('Viewer', 'viewer', 'Read-only access', 1)
ON CONFLICT (code) DO NOTHING;

-- Grant permissions
GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA public TO postgres;
GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public TO postgres;
