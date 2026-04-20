# TravelPlanner API 文档

## 基础信息

- 服务地址：`http://localhost:8083`
- 上下文路径：`/api`
- API Base URL：`http://localhost:8083/api`
- Swagger UI：`http://localhost:8083/api/swagger-ui.html`
- OpenAPI：`http://localhost:8083/api/v3/api-docs`

## 响应说明

当前项目并非所有接口都使用统一 `code/data/message` 包装，主要有三类返回：

1. `AgentController`：返回 `AgentResponseVO`（JSON）或 `SseEmitter`
2. `AppController`：返回 `String` / `ReportVO` / `Flux<String>` / `Flux<ServerSentEvent<String>>` / `SseEmitter`
3. `RagController`：返回 `Flux<ServerSentEvent<String>>`

请以前端实际解析类型和 Swagger 文档为准。

---

## 1. 智能体 API（`/agent`）

### 1.1 同步执行任务
- **URL**：`POST /api/agent/execute`
- **Query 参数**：
  - `prompt` (string, required)
- **说明**：使用 `PlnnerManus` 执行任务并同步返回

**示例请求**
```bash
curl -X POST "http://localhost:8083/api/agent/execute?prompt=帮我规划北京三日游"
```

**示例响应（AgentResponseVO）**
```json
{
  "status": "success",
  "result": "为你规划了北京三日游路线...",
  "agentState": "IDLE"
}
```

### 1.2 高级同步执行
- **URL**：`POST /api/agent/execute/advanced`
- **请求体**：`application/json`
- **说明**：支持会话、系统提示词、最大步数等参数

**请求体示例**
```json
{
  "prompt": "帮我规划上海两日游",
  "sessionId": "session-001",
  "systemPrompt": "你是一个专业旅游规划师",
  "maxSteps": 12
}
```

### 1.3 流式执行（SSE）
- **URL**：`GET /api/agent/stream`
- **Query 参数**：
  - `prompt` (string, required)
- **返回类型**：`text/event-stream`（`SseEmitter`）

**示例请求**
```bash
curl -N "http://localhost:8083/api/agent/stream?prompt=生成杭州周末行程"
```

### 1.4 高级流式执行（SSE）
- **URL**：`POST /api/agent/stream/advanced`
- **请求体**：同 1.2
- **返回类型**：`SseEmitter`

### 1.5 获取智能体状态
- **URL**：`GET /api/agent/status`
- **说明**：返回智能体名称、状态、当前步骤、最大步数、可用工具数、活跃连接数

### 1.6 重置智能体
- **URL**：`POST /api/agent/reset`
- **说明**：重置到初始状态

### 1.7 关闭流式连接
- **URL**：`POST /api/agent/stream/close/{sessionId}`
- **Path 参数**：
  - `sessionId` (string, required)
- **说明**：手动关闭指定 SSE 会话

---

## 2. AI Chat API（`/ai`）

> 以下接口均为 `GET`，常用参数：`message`、`chatId`

### 2.1 同步对话
- **URL**：`GET /api/ai/chat`
- **参数**：
  - `message` (string, required)
  - `chatId` (string, required)
- **返回**：`ResponseEntity<String>`

### 2.2 流式对话（Flux 字符串）
- **URL**：`GET /api/ai/chat/stream`
- **返回**：`Flux<String>`（`text/event-stream`）

### 2.3 流式对话（SSE Event）
- **URL**：`GET /api/ai/chat/stream-sse`
- **返回**：`Flux<ServerSentEvent<String>>`

### 2.4 流式对话（SseEmitter）
- **URL**：`GET /api/ai/chat/stream-sse-emitter`
- **返回**：`SseEmitter`（默认 3 分钟超时）

### 2.5 结构化报告
- **URL**：`GET /api/ai/chat/report`
- **返回**：`ReportVO`

### 2.6 工具增强流式对话
- **URL**：`GET /api/ai/chat/tools`
- **返回**：`Flux<ServerSentEvent<String>>`

### 2.7 工具增强流式对话（带回调）
- **URL**：`GET /api/ai/chat/tools/callback`
- **返回**：`Flux<ServerSentEvent<String>>`

---

## 3. RAG API（`/rag`）

### 3.1 流式知识库问答
- **URL**：`GET /api/rag/chat`
- **参数**：
  - `message` (string, required)
  - `chatId` (string, required)
- **返回**：`Flux<ServerSentEvent<String>>`

**示例请求**
```bash
curl -N "http://localhost:8083/api/rag/chat?message=北京地铁出行建议&chatId=rag-001"
```

---

## 4. 前端调用示例

### 4.1 同步接口（fetch）
```javascript
async function runAgent() {
  const url = "http://localhost:8083/api/agent/execute?prompt=帮我规划北京三日游";
  const res = await fetch(url, { method: "POST" });
  const data = await res.json();
  console.log(data);
}
```

### 4.2 SSE 流式接口（EventSource）
```javascript
function runAgentStream() {
  const url = "http://localhost:8083/api/agent/stream?prompt=帮我规划北京三日游";
  const es = new EventSource(url);

  es.onmessage = (e) => {
    console.log("chunk:", e.data);
  };

  es.onerror = (e) => {
    console.error("sse error:", e);
    es.close();
  };
}
```

### 4.3 高级同步接口（axios）
```javascript
import axios from "axios";

async function runAgentAdvanced() {
  const payload = {
    prompt: "帮我规划上海两日游",
    sessionId: "session-001",
    systemPrompt: "你是专业旅游规划师",
    maxSteps: 12
  };

  const res = await axios.post(
    "http://localhost:8083/api/agent/execute/advanced",
    payload
  );
  console.log(res.data);
}
```

---

## 5. 说明与建议

- 参数校验失败会返回 4xx，请优先检查必填参数（如 `prompt`、`message`、`chatId`）。
- 调试 SSE 接口推荐优先使用 `curl -N`、浏览器 `EventSource` 或 Postman Streaming。
- 生产环境建议在网关层增加超时、重试、鉴权与限流策略。