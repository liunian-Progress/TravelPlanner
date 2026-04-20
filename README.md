# TravelPlanner - 智能旅游规划助手

![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4.4-brightgreen?style=flat-square)
![Spring AI](https://img.shields.io/badge/Spring%20AI-1.0.0-brightgreen?style=flat-square)
![Java](https://img.shields.io/badge/Java-17-orange?style=flat-square)
![License](https://img.shields.io/badge/License-MIT-blue?style=flat-square)

`TravelPlanner` 是一个基于 `Spring Boot + Spring AI` 的旅游智能体项目，支持：
- 智能体多步骤规划（ReAct + Tool Calling）
- SSE 流式响应
- RAG 知识增强问答
- 结构化行程生成（Excel / PDF）

项目围绕“AI+文旅”场景设计，强调可解释、可扩展和可落地。

## 项目介绍

`TravelPlanner` 面向“旅游咨询 + 行程规划 + 结果生成”全流程场景，提供从自然语言输入到结构化输出的一体化能力。系统以 `PlnnerManus` 智能体为核心，通过 ReAct 推理与工具调用协同，自动完成需求拆解、信息检索、路线规划和结果整理。

与传统旅游助手相比，本项目不仅回答问题，还能执行任务：一方面通过流式接口实时回传思考与执行过程，提升交互体验；另一方面结合 RAG 机制引入本地旅游知识库，增强专业性与稳定性；最终可生成 Excel/PDF 等可交付成果，便于直接使用与分享。

## 核心能力

### 1) 智能体规划（PlnnerManus）
- 通过 `PlnnerManus` 统一编排任务流程
- 支持系统提示词和最大执行步数动态调整
- 通过状态机跟踪执行状态（`IDLE`/执行中等）

### 2) 工具调用（Tool Calling）
已集成多种旅游场景工具：
- `WebSearchTool`：实时信息搜索
- `MapPlanningTool`：路线规划
- `TuniuTravelTool`：旅游信息获取
- `ExcelGenerationTool`：生成行程表
- `PDFGenerationTool`：生成报告
- `WebScrapingTool`、`FileOperationTool`、`ResourceDownloadTool` 等

### 3) 流式交互（SSE）
- 支持普通流式和高级流式接口
- 服务端维护活跃连接并提供手动关闭能力
- 通过事件类型区分 `start`、`step`、`complete`、`error` 等阶段

### 4) RAG 知识增强
- 基于 `PostgreSQL + pgvector` 的向量检索
- 支持 Markdown 文档导入与检索增强回答
- 适合旅游攻略、城市指南等知识问答

### 5) 会话与记忆
- Redis 支持会话上下文管理
- 支持按 `sessionId/chatId` 进行多轮连续对话

## 技术栈

### 后端
- `Spring Boot 3.4.4`
- `Spring AI 1.0.0`
- `Alibaba DashScope`（Qwen）
- `MyBatis-Plus 3.5.12`
- `PostgreSQL + pgvector`
- `Redis`
- `Knife4j(OpenAPI 3)`

### 前端（frontend）
- `Vue 3`
- `Vite`
- `Element Plus`
- `Pinia`
- `Axios`

## 目录结构

```text
travel-planner/
├── src/main/java/com/qluasds/travelplanner/
│   ├── TravelPlannerApplication.java   # Spring Boot 启动入口
│   ├── agent/                          # 智能体核心（Base/ReAct/ToolCall/PlnnerManus）
│   ├── controller/                     # API 控制层（Agent/App/Rag）
│   ├── service/
│   │   ├── api/                        # 服务接口定义
│   │   └── impl/                       # 服务实现（含 SSE 会话管理）
│   ├── tools/                          # 工具注册与工具实现
│   ├── rag/                            # RAG（检索增强、向量存储、文档处理）
│   ├── llm/                            # ChatClient、Advisor、ChatMemory
│   ├── domain/                         # DTO/Entity 等领域模型
│   ├── dao/mapper/                     # 持久化对象与数据访问
│   ├── config/                         # Redis、OpenAPI、Web、序列化配置
│   ├── constant/                       # 常量（路径、状态、事件名等）
│   └── utils/                          # 通用工具类
├── src/main/resources/
│   ├── application.yml                 # 主配置（端口、上下文、数据库等）
│   ├── application-local.yml           # 本地环境配置
│   ├── document/                       # RAG 文档语料
│   └── markdown/                       # 业务文档与指南
├── frontend/                           # 前端工程（Vue3 + Vite）
├── pom.xml                             # Maven 依赖与构建配置
└── README.md                           # 项目说明文档
```

## 快速开始

### 环境要求
- `JDK 17+`
- `Maven 3.8+`
- `PostgreSQL 14+`（需安装 `pgvector`）
- `Redis 6+`

### 1) 配置参数
在 `src/main/resources/application-local.yml` 或启动环境变量中补齐以下配置：

```properties
ai.dashscope.api-key=你的DashScopeKey
search.api.key=你的搜索服务Key
tuniu.api.key=可选
baidu.map.api.key=可选
baidu.map.api.sk=可选
```

默认端口与上下文：
- `server.port=8083`
- `server.servlet.context-path=/api`

### 2) 启动后端
```bash
mvn clean package
java -jar target/travel-planner-backend-0.0.1-SNAPSHOT.jar
```

### 3) 启动前端（可选）
```bash
cd frontend
npm install
npm run dev
```

## API 速览

后端基础地址：`http://localhost:8083/api`

### Agent（智能体接口）
- `POST /agent/execute`
  - 参数：`prompt`（`RequestParam`，必填）
  - 说明：同步执行任务，返回 `AgentResponseVO`
- `POST /agent/execute/advanced`
  - 参数：`AgentRequestVO`（JSON）
  - 说明：高级同步执行，支持 `sessionId`、`systemPrompt`、`maxSteps`
- `GET /agent/stream`
  - 参数：`prompt`（`RequestParam`，必填）
  - 说明：SSE 流式执行，实时返回执行过程
- `POST /agent/stream/advanced`
  - 参数：`AgentRequestVO`（JSON）
  - 说明：高级 SSE 流式执行
- `GET /agent/status`
  - 说明：查询智能体状态、当前步骤、活跃连接数等
- `POST /agent/reset`
  - 说明：重置智能体状态
- `POST /agent/stream/close/{sessionId}`
  - 说明：手动关闭指定 SSE 会话

### AI Chat（通用对话接口）
- `GET /ai/chat`
  - 参数：`message`、`chatId`
  - 说明：同步对话
- `GET /ai/chat/stream`
  - 参数：`message`、`chatId`
  - 说明：`text/event-stream` 流式对话（Flux 字符串）
- `GET /ai/chat/stream-sse`
  - 参数：`message`、`chatId`
  - 说明：SSE 事件流返回（`ServerSentEvent<String>`）
- `GET /ai/chat/stream-sse-emitter`
  - 参数：`message`、`chatId`
  - 说明：基于 `SseEmitter` 的流式对话（3 分钟超时）
- `GET /ai/chat/report`
  - 参数：`message`、`chatId`
  - 说明：结构化输出 `ReportVO`
- `GET /ai/chat/tools`
  - 参数：`message`、`chatId`
  - 说明：启用工具调用的流式对话
- `GET /ai/chat/tools/callback`
  - 参数：`message`、`chatId`
  - 说明：启用工具调用 + 回调的流式对话

### RAG（知识库问答接口）
- `GET /rag/chat`
  - 参数：`message`、`chatId`
  - 说明：RAG 流式问答（`ServerSentEvent<String>`）

### 常用调用示例
```bash
# 1) 智能体同步执行
curl -X POST "http://localhost:8083/api/agent/execute?prompt=帮我规划3天北京行程"

# 2) 智能体高级执行
curl -X POST "http://localhost:8083/api/agent/execute/advanced" \
  -H "Content-Type: application/json" \
  -d "{\"prompt\":\"规划上海两日游\",\"sessionId\":\"s1\",\"maxSteps\":15}"

# 3) 智能体流式执行（SSE）
curl -N "http://localhost:8083/api/agent/stream?prompt=给我生成杭州周末路线"

# 4) 通用聊天
curl "http://localhost:8083/api/ai/chat?message=推荐成都美食&chatId=demo1"

# 5) RAG 流式问答
curl -N "http://localhost:8083/api/rag/chat?message=北京地铁出行建议&chatId=rag1"
```

### 文档地址
- Swagger UI：`http://localhost:8083/api/swagger-ui.html`
- OpenAPI JSON：`http://localhost:8083/api/v3/api-docs`

## 项目创新点（用于答辩/申报）

项目紧扣“人工智能+”与文旅数字化升级导向，采用“智能体决策 + SSE 实时反馈 + RAG 知识增强”一体化架构：前端可持续获取规划过程，后端按会话状态动态调优行程与资源建议，并通过工具链自动生成结构化成果（如 Excel/PDF）。相比传统静态攻略，项目在多轮交互、可解释推理、低延迟反馈与工程化落地方面具备明显创新性。

## License

MIT
