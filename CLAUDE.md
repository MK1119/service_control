# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

SmartCache Cloud Platform - AI Agent云平台，基于微服务架构，提供多租户AI智能体管理、模型路由、知识库RAG、飞书机器人集成和预测服务。

## Tech Stack

- **Backend**: Java 17, Spring Boot 3.2, Spring Cloud 2023
- **Frontend**: React 18, Ant Design 5, TypeScript, Vite
- **Database**: PostgreSQL 15 + pgvector (向量存储), Redis 7
- **ORM**: MyBatis-Plus 3.5
- **AI Models**: OpenAI兼容格式 (通义/DeepSeek/OpenAI/Ollama/vLLM)

## Project Structure

```
cloud_platform/
├── sc-common/           # 公共模块 (响应封装、JWT、Redis工具)
├── sc-gateway/          # 网关服务 (JWT认证、租户隔离、限流、路由)
├── sc-admin-service/    # 管理服务 (租户/用户/RBAC/Agent配置)
├── sc-model-service/    # 模型服务 (供应商管理、智能路由、连通性检测)
├── sc-agent-service/    # Agent服务 (ReAct循环、Tool执行、Memory、Hook)
├── sc-knowledge-service/# 知识库服务 (文档处理、Embedding、RAG检索)
├── sc-channel-service/  # 渠道服务 (飞书机器人、事件处理、验签去重)
├── forecast-service/    # 预测服务 (时间序列、LLM预测)
├── web-admin/           # 前端管理台 (React + Ant Design Pro)
└── deploy/k8s/          # Kubernetes部署配置
```

## Build Commands

```bash
# 构建整个项目
mvn clean package -DskipTests

# 构建单个服务
mvn clean package -pl sc-gateway -am

# 启动单个服务
java -jar sc-gateway/target/sc-gateway-1.0.0-SNAPSHOT.jar

# 前端开发
cd web-admin && npm install && npm run dev

# 前端构建
cd web-admin && npm run build
```

## Docker Commands

```bash
# 开发环境 (MySQL + 热重载)
docker-compose -f docker-compose.dev.yml up -d

# 生产环境 (PostgreSQL + pgvector)
docker-compose up -d

# 初始化数据库
psql -h localhost -U postgres -f init.sql
```

## Service Ports

| Service | Port |
|---------|------|
| sc-gateway | 8080 |
| sc-admin-service | 8081 |
| sc-model-service | 8082 |
| sc-agent-service | 8083 |
| sc-knowledge-service | 8084 |
| sc-channel-service | 8085 |
| forecast-service | 8086 |
| PostgreSQL | 5432 |
| Redis | 6379 |

## API Routes (via Gateway)

- `/api/admin/**` → sc-admin-service
- `/api/model/**` → sc-model-service
- `/api/agent/**` → sc-agent-service
- `/api/knowledge/**` → sc-knowledge-service
- `/api/channel/**` → sc-channel-service
- `/api/forecast/**` → forecast-service

## Key Concepts

### 多租户隔离
- 每个请求通过Header传递 `tenant_id`
- 网关自动提取JWT中的租户信息
- 数据层通过 `TenantContext` 实现行级隔离

### Agent ReAct循环
1. Think: LLM分析用户输入，决定是否需要工具
2. Act: 执行工具调用 (API/DB/文件/代码)
3. Observe: 获取工具执行结果
4. 重复直到LLM给出最终回答

### RAG流程
1. 文档上传 → 解析(PDF/DOCX/HTML) → 分块
2. Embedding向量化 → 存储到pgvector
3. 查询时: 向量相似度搜索 + 关键词混合搜索
4. 组装上下文 → 调用LLM生成回答

### 模型路由
- 支持租户级路由配置
- 加权随机选择可用供应商
- 自动故障转移和健康检查

## Environment Variables

```bash
# 数据库
DB_HOST=localhost
DB_PORT=5432
DB_USERNAME=postgres
DB_PASSWORD=your_password

# Redis
REDIS_HOST=localhost
REDIS_PORT=6379

# JWT
JWT_SECRET=your-jwt-secret-key

# 模型API
OPENAI_API_KEY=sk-xxx
DEEPSEEK_API_KEY=sk-xxx
TONGYI_API_KEY=sk-xxx

# 飞书
FEISHU_APP_ID=cli_xxx
FEISHU_APP_SECRET=xxx
FEISHU_VERIFICATION_TOKEN=xxx
FEISHU_ENCRYPT_KEY=xxx
```

## Coding Conventions

- 使用 `@Data`、`@RequiredArgsConstructor` Lombok注解
- Service层使用 `IService/ServiceImpl` 模式
- 表名前缀: `t_`
- 逻辑删除: `@TableLogic`
- 时间字段自动填充: `@TableField(fill = FieldFill.INSERT)`
- 统一响应格式: `R<T>` (code/msg/data)
