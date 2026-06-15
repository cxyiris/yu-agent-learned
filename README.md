# Yu AI Agent

> 基于 Spring Boot、Spring AI、Vue 3 的 AI Agent 工作台，集成多会话聊天、RAG、工具调用、MCP 工具、执行过程可视化、图片搜索和 PDF 生成能力。

## 项目展示

### 应用入口

![应用入口](docs/images/home.png)

### YuManus 多会话工作台

![YuManus 多会话工作台](docs/images/manus-workspace.png)

### LoveApp 聊天页面

![LoveApp 聊天页面](docs/images/love-chat.png)

## 项目简介

Yu AI Agent 是一个用于学习和实践 AI Agent 的全栈项目。后端基于 Spring Boot 和 Spring AI，支持 DashScope / 通义千问、Ollama、本地工具调用、MCP 工具调用、RAG 检索增强和 SSE 流式输出；前端基于 Vue 3 + Vite，提供多会话聊天、Agent 执行过程可视化和图片结果展示。

项目包含两个主要应用：

- `LoveApp`：恋爱咨询类 AI 应用，支持流式对话、会话 ID 和 RAG 增强。
- `YuManus`：Manus 风格通用智能体，支持工具选择、工具执行、执行过程事件流和多会话上下文。

同时包含一个独立 MCP 子项目：

- `yu-image-search-mcp`：图片搜索 MCP Server，通过 Pexels API 为 Agent 提供图片搜索能力。

## 功能特性

- 多应用入口：LoveApp 与 YuManus 独立入口。
- 多会话管理：前端支持新建、切换、删除会话；YuManus 后端支持按 `chatId` 隔离上下文。
- SSE 流式输出：支持实时返回聊天内容和 Agent 执行事件。
- Agent 执行过程可视化：展示 `step_start`、`thinking`、`tool_call`、`tool_result`、`final_answer`、`error`。
- 工具调用能力：网页搜索、网页抓取、文件操作、资源下载、终端操作、时间查询、PDF 生成等。
- MCP 工具集成：支持外部 MCP Server，包括高德地图 MCP 和图片搜索 MCP。
- RAG 检索增强：支持本地 Markdown 文档、DashScope 云知识库和 pgvector。
- 图片结果展示：前端可自动识别工具结果中的图片 URL 并渲染为图片网格。
- PDF 图片写入：PDF 工具支持 `<img>URL</img>` 标签，并会清洗模型生成的异常图片 URL。
- 隐私配置隔离：真实 API Key 和本地配置文件通过 `.gitignore` 排除。

## 项目完善度

当前项目已经具备一个完整 AI Agent 作品的核心能力：

- 有后端 Agent 框架和前端交互界面。
- 有工具调用和 MCP 工具扩展。
- 有 RAG、会话、流式响应、执行过程可视化。
- 有示例配置、README、隐私隔离和基础构建验证。

仍建议继续完善：

- 将前端 `localStorage` 会话升级为数据库持久化。
- 为 `TerminalOperationTool`、`FileOperationTool` 等高风险工具增加权限开关和执行确认。
- 增加 RAG 文档管理页面，支持上传、删除、重建索引。
- 增加文件结果管理页面，集中展示生成的 PDF 和下载资源。
- 扩展 Docker Compose 配置，继续完善 MCP、Ollama 等更多服务的一键启动。
- 增加 GitHub Actions，自动执行后端编译、前端构建和密钥扫描。
- 增加更完整的单元测试、集成测试和外部 API mock。

## 技术栈

后端：

- Java 21
- Spring Boot 3.4.x
- Spring AI
- Spring AI Alibaba / DashScope
- Spring AI MCP Client
- pgvector
- iText PDF
- Hutool
- Jsoup

前端：

- Vue 3
- Vite
- Vue Router
- Axios
- Lucide Vue

子项目：

- `yu-image-search-mcp`：Spring Boot MCP Server

## 项目结构

```text
.
|-- src/                         # 主 Spring Boot 后端
|   |-- main/java/com/yupi/yuaiagent
|   |   |-- agent/               # Agent、事件、会话、循环检测
|   |   |-- app/                 # LoveApp 应用逻辑
|   |   |-- Rag/                 # RAG 配置和工具类
|   |   |-- tools/               # 本地工具实现
|   |   |-- controller/          # REST 和 SSE 接口
|   |   |-- chatMemory/          # 对话记忆
|   |   `-- config/              # 跨域等配置
|   `-- main/resources
|       |-- application.yml
|       |-- application-local.example.yml
|       `-- mcp-servers.example.json
|-- yu-ai-agent-frontend/        # Vue 3 + Vite 前端
|-- yu-image-search-mcp/         # 图片搜索 MCP Server
`-- docs/images/                 # README 展示截图
```

## 环境要求

- JDK 21
- Maven 3.9+，也可以使用项目自带 Maven Wrapper
- Node.js 18+ 和 npm
- PostgreSQL + pgvector，如果启用向量数据库
- Ollama，可选，仅使用本地模型时需要

## 配置说明

不要提交真实 API Key、数据库密码和本地路径。

首次运行前复制示例配置：

```bash
cp src/main/resources/application-local.example.yml src/main/resources/application-local.yml
cp src/main/resources/mcp-servers.example.json src/main/resources/mcp-servers.json
```

Windows PowerShell：

```powershell
Copy-Item src/main/resources/application-local.example.yml src/main/resources/application-local.yml
Copy-Item src/main/resources/mcp-servers.example.json src/main/resources/mcp-servers.json
```

常见环境变量：

```text
DASHSCOPE_API_KEY=your_dashscope_api_key
SEARCH_API_KEY=your_search_api_key
PEXELS_API_KEY=your_pexels_api_key
AMAP_MAPS_API_KEY=your_amap_maps_api_key
```

常见需要替换的配置：

- `spring.ai.dashscope.api-key`：阿里云百炼 / DashScope API Key。
- `search-api.api-key`：网页搜索工具使用的 API Key。
- `pexels.api-key`：图片搜索 MCP 服务使用的 Pexels API Key。
- `spring.datasource.url`：数据库连接地址。
- `spring.datasource.username`：数据库用户名。
- `spring.datasource.password`：数据库密码。
- `AMAP_MAPS_API_KEY`：高德地图 MCP 服务 API Key。

## 启动后端

```bash
./mvnw spring-boot:run
```

Windows PowerShell：

```powershell
.\mvnw.cmd spring-boot:run
```

后端默认地址：

```text
http://localhost:8123/api
```

接口文档地址：

```text
http://localhost:8123/api/swagger-ui.html
```

## 启动前端

```bash
cd yu-ai-agent-frontend
npm install
npm run dev
```

默认访问：

```text
http://localhost:5173
```

前端默认请求后端：

```text
/api
```

本地开发时，Vite 会把 `/api` 代理到：

```text
http://localhost:8123
```

## 使用 Docker Compose 启动

项目已提供基础容器化配置，可通过 Docker Compose 一次性启动 PostgreSQL、后端和前端。

首次使用前复制环境变量示例：

```bash
cp .env.example .env
```

Windows PowerShell：

```powershell
Copy-Item .env.example .env
```

然后编辑 `.env`，填入真实 API Key：

```text
DASHSCOPE_API_KEY=your_dashscope_api_key
SEARCH_API_KEY=your_search_api_key
PEXELS_API_KEY=your_pexels_api_key
AMAP_MAPS_API_KEY=your_amap_maps_api_key
```

构建并启动：

```bash
docker compose up -d --build
```

启动后访问：

```text
前端：http://localhost:5173
后端：http://localhost:8123/api
Swagger：http://localhost:8123/api/swagger-ui.html
PostgreSQL：localhost:5432
```

查看日志：

```bash
docker compose logs -f backend
docker compose logs -f frontend
```

停止服务：

```bash
docker compose down
```

如果需要同时构建图片搜索 MCP 服务：

```bash
docker compose --profile mcp up -d --build image-search-mcp
```

相关文件：

```text
Dockerfile                              # 后端镜像
docker-compose.yml                      # 多服务编排
.env.example                            # 环境变量示例
src/main/resources/application-docker.yml
yu-ai-agent-frontend/Dockerfile
yu-ai-agent-frontend/nginx.conf
yu-image-search-mcp/Dockerfile
```

## 启动图片搜索 MCP 服务

```bash
cd yu-image-search-mcp
../mvnw package
java -Dspring.ai.mcp.server.stdio=true -Dspring.main.web-application-type=none -Dlogging.pattern.console= -jar target/yu-image-search-mcp-0.0.1-SNAPSHOT.jar
```

Windows PowerShell：

```powershell
cd yu-image-search-mcp
..\mvnw.cmd package
java -Dspring.ai.mcp.server.stdio=true -Dspring.main.web-application-type=none -Dlogging.pattern.console= -jar target/yu-image-search-mcp-0.0.1-SNAPSHOT.jar
```

使用图片搜索前请确保配置 `PEXELS_API_KEY`。

## 主要接口

```text
GET /api/ai/love_app/chat/sse?message=xxx&chatId=love-xxx
GET /api/ai/manus/chat?message=xxx&chatId=manus-xxx
GET /api/ai/manus/chat/clear?chatId=manus-xxx
```

YuManus 的 SSE 事件类型：

```text
step_start
thinking
tool_call
tool_result
final_answer
error
```


## English Summary

Yu AI Agent is a full-stack AI Agent workspace built with Spring Boot, Spring AI, and Vue 3. It supports streaming chat, multiple sessions, RAG, local tools, MCP tools, visualized agent execution events, image search, and PDF generation.

Before publishing, keep all local secrets in ignored config files or environment variables.
