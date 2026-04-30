# TravelPlanner API 文档

## 基础信息

- 服务地址：`http://localhost:8080`
- API Base URL：`http://localhost:8080`
- Swagger UI：`http://localhost:8080/swagger-ui.html`
- OpenAPI JSON：`http://localhost:8080/v3/api-docs`

### 认证方式

登录/注册后获取 Token，后续请求通过以下两种方式传递：

- Header：`Authorization: Bearer <token>`
- Query 参数：`?token=<token>`

### 响应格式

所有接口返回统一 JSON 格式：

```json
{
  "code": 0,
  "message": "操作成功",
  "data": { }
}
```

- `code: 0` 成功，`code: 1` 失败
- 流式接口（SSE）不适用此格式，直接返回 `text/event-stream`

---

## 1. 认证接口（`/auth`）

### 1.1 注册

```
POST /auth/register
Content-Type: application/json

{
  "username": "string (2-20位)",
  "password": "string (4-50位)"
}
```

**成功响应：**
```json
{
  "code": 0,
  "data": {
    "token": "xxx",
    "username": "xxx",
    "userId": 1
  }
}
```

### 1.2 登录

```
POST /auth/login
Content-Type: application/json

{
  "username": "string",
  "password": "string"
}
```

**响应格式同注册。**

### 1.3 登出

```
POST /auth/logout
Content-Type: application/json

{
  "token": "xxx"
}
```

---

## 2. 智能体接口（`/agent`）

### 2.1 同步执行

```
POST /agent/execute?prompt=从济南出发去苏州，玩3天，2人，预算2000
```

| 参数 | 位置 | 类型 | 必填 | 说明 |
|------|------|------|------|------|
| prompt | Query | string | 是 | 旅行需求描述 |

**响应：**
```json
{
  "status": "success",
  "result": "一、📋 行程概览 ...",
  "agentState": "IDLE"
}
```

### 2.2 高级同步执行

```
POST /agent/execute/advanced
Content-Type: application/json

{
  "prompt": "string (必填)",
  "sessionId": "string (可选)",
  "systemPrompt": "string (可选，自定义系统提示词)",
  "maxSteps": 12
}
```

### 2.3 流式执行（SSE）★ 主要接口

```
GET /agent/stream?prompt=从济南出发去苏州，玩3天，2人，预算2000
```

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| prompt | string | 是 | 旅行需求描述 |

**返回：** `text/event-stream`

**SSE 事件类型：**

| 事件 | 数据格式 | 说明 |
|------|----------|------|
| 匿名消息 | `[STATUS] 正在执行第 1 步...` | 执行进度（显示在步骤面板） |
| 匿名消息 | `一、📋 行程概览...` | 报告内容流式输出 |
| `excel` | `D:\...\tmp\excel\itinerary.xlsx` | Excel 文件路径（显示下载按钮） |
| `done` | `[DONE]` | 规划完成 |
| `error` | `错误信息` | 执行出错 |

**前端调用示例（EventSource）：**
```javascript
const url = '/agent/stream?prompt=' + encodeURIComponent(prompt)
const es = new EventSource(url)

es.onmessage = (e) => {
  if (e.data.startsWith('[STATUS]')) {
    // 进度更新
    steps.value.push(e.data.replace('[STATUS] ', ''))
  } else {
    // 报告内容追加
    planText.value += e.data
  }
}

es.addEventListener('excel', (e) => {
  excelPath.value = e.data  // 显示下载按钮
})

es.addEventListener('done', () => {
  es.close()
  loading.value = false
})
```

### 2.4 高级流式执行

```
POST /agent/stream/advanced
Content-Type: application/json

{
  "prompt": "string (必填)",
  "sessionId": "string",
  "systemPrompt": "string",
  "maxSteps": 12
}
```

返回格式同 2.3。

### 2.5 查询状态

```
GET /agent/status
```

**响应：**
```json
{
  "status": "success",
  "agentState": "IDLE",
  "currentStep": 0,
  "maxSteps": 12,
  "availableTools": 11,
  "activeConnections": 0
}
```

### 2.6 重置智能体

```
POST /agent/reset
```

### 2.7 关闭 SSE 连接

```
POST /agent/stream/close/{sessionId}
```

---

## 3. AI 对话接口（`/ai`）

### 3.1 同步对话

```
GET /ai/chat?message=北京有什么好玩的&chatId=chat_001
```

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| message | string | 是 | 用户消息 |
| chatId | string | 是 | 会话 ID，用于多轮对话记忆 |

### 3.2 流式对话（Flux 字符串）

```
GET /ai/chat/stream?message=推荐成都美食&chatId=chat_001
```

返回 `text/event-stream`，每条数据为文本块。

### 3.3 流式对话（SSE 事件）

```
GET /ai/chat/stream-sse?message=推荐成都美食&chatId=chat_001
```

返回 `Flux<ServerSentEvent<String>>`，支持 `done` 事件标记结束。

### 3.4 流式对话（SseEmitter）

```
GET /ai/chat/stream-sse-emitter?message=推荐成都美食&chatId=chat_001
```

基于 `SseEmitter`，超时时间 3 分钟。**前端 Chat.vue 使用此接口。**

### 3.5 结构化报告

```
GET /ai/chat/report?message=杭州三日游&chatId=chat_001
```

### 3.6 工具增强流式对话

```
GET /ai/chat/tools?message=搜索北京到上海的火车&chatId=chat_001
```

### 3.7 工具增强流式对话（带回调）

```
GET /ai/chat/tools/callback?message=搜索北京到上海的火车&chatId=chat_001
```

---

## 4. RAG 知识库问答（`/rag`）

```
GET /rag/chat?message=北京有哪些著名景点&chatId=rag_001
```

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| message | string | 否 | 用户问题 |
| chatId | string | 否 | 会话 ID |

返回 `Flux<ServerSentEvent<String>>`，流式输出回答。

**示例请求：**
```bash
curl -N "http://localhost:8080/rag/chat?message=北京地铁怎么坐&chatId=test"
```

---

## 5. 聊天记录接口（`/chat`）

### 5.1 获取会话列表

```
GET /chat/sessions
```

**响应：**
```json
{
  "code": 0,
  "data": [
    {
      "chatId": "chat_xxx",
      "title": "北京有什么好玩的",
      "messageCount": 5,
      "createTime": "2026-04-28T12:00:00"
    }
  ]
}
```

### 5.2 获取历史消息

```
GET /chat/history/{chatId}
```

**响应：**
```json
{
  "code": 0,
  "data": [
    { "role": "user", "content": "北京有什么好玩的" },
    { "role": "assistant", "content": "北京有很多著名景点..." }
  ]
}
```

---

## 6. 文件下载（`/files`）

```
GET /files/excel/{filename}
```

下载智能体生成的 Excel 行程表。

| 参数 | 位置 | 说明 |
|------|------|------|
| filename | Path | Excel 文件名，必须以 `.xlsx` 结尾，不含路径分隔符 |

---

## 7. 前端路由（SPA）

| 路径 | 页面 |
|------|------|
| `/` | 首页 |
| `/agent` | 智能体规划 |
| `/chat` | AI 对话 |
| `/rag` | 知识库问答 |
| `/login` | 登录 |
| `/register` | 注册 |

所有不含 `.` 的未匹配路径均转发到 `index.html`，由 Vue Router（Hash 模式）处理。

---

## curl 调用速查

```bash
# 注册
curl -X POST "http://localhost:8080/auth/register" \
  -H "Content-Type: application/json" \
  -d '{"username":"test","password":"1234"}'

# 登录
curl -X POST "http://localhost:8080/auth/login" \
  -H "Content-Type: application/json" \
  -d '{"username":"test","password":"1234"}'

# 智能体同步执行
curl -X POST "http://localhost:8080/agent/execute?prompt=北京三日游"

# 智能体 SSE 流式
curl -N "http://localhost:8080/agent/stream?prompt=杭州周末游"

# AI 对话
curl "http://localhost:8080/ai/chat?message=推荐景点&chatId=demo"

# AI 流式对话
curl -N "http://localhost:8080/ai/chat/stream-sse?message=推荐景点&chatId=demo"

# RAG 问答
curl -N "http://localhost:8080/rag/chat?message=北京景点&chatId=demo"

# 下载 Excel
curl -O "http://localhost:8080/files/excel/itinerary_1714300000000.xlsx"
```
