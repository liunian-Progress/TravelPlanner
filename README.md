# TravelPlanner - 智能旅游规划助手

![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4.4-brightgreen?style=flat-square)
![Spring AI](https://img.shields.io/badge/Spring%20AI-1.0.0-brightgreen?style=flat-square)
![Java](https://img.shields.io/badge/Java-17-orange?style=flat-square)
![Vue](https://img.shields.io/badge/Vue-3.5-blue?style=flat-square)

基于 Spring Boot + Spring AI + Vue 3 的旅游智能体项目，支持 AI 多步骤行程规划、SSE 流式对话、RAG 知识增强问答、Excel 行程表生成。

## 功能模块

| 模块 | 说明 |
|------|------|
| **智能体规划** | PlnnerManus 智能体自动拆解旅行需求，多步骤调用工具（搜索火车票/酒店/景点/地图路线），生成结构化行程报告并导出 Excel |
| **AI 对话** | SSE 流式响应，支持 Redis 会话记忆（7天），多轮连续对话 |
| **知识库问答** | RAG 增强检索，基于 PostgreSQL + pgvector，启动时自动加载本地旅行知识库 |
| **用户系统** | 注册 / 登录 / Token 认证 |

## 技术栈

### 后端
- Spring Boot 3.4.4
- Spring AI 1.0.0（Alibaba DashScope）
- MyBatis-Plus 3.5.12
- PostgreSQL 14+ + pgvector
- Redis 6+
- Knife4j（OpenAPI 3 文档）

### 前端
- Vue 3（Composition API）
- Vite 6
- Element Plus
- Vue Router + Pinia

### 外部 API
- DashScope（deepseek-v3.2 / deepseek-v4-flash）
- 高德地图 API（地理编码、路线规划）
- SearchAPI.io（网络搜索）
- 途牛 API（机票酒店查询）
- 火车票查询 API

## 目录结构

```
travel-planner/
├── src/main/java/com/qluasds/travelplanner/
│   ├── TravelPlannerApplication.java    # 启动入口
│   ├── agent/                           # 智能体核心（BaseAgent → ReActAgent → ToolCallAgent → PlnnerManus）
│   ├── controller/                      # API 控制器
│   ├── service/api/ + impl/             # 服务层
│   ├── tools/                           # 工具实现（地图/搜索/Excel/火车票等）
│   ├── rag/                             # RAG（向量存储/文档加载/检索）
│   ├── llm/                             # ChatClient / Advisor / ChatMemory
│   ├── domain/ + dao/                   # 数据模型与持久化
│   └── config/                          # 配置类
├── src/main/resources/
│   ├── application.yml                  # 主配置
│   ├── application-local.yml            # 本地环境（API Key 等）
│   └── document/                        # RAG 知识库语料（Markdown）
├── frontend/                            # Vue 3 前端
│   ├── src/views/                       # 页面组件
│   ├── src/utils/                       # 工具函数
│   └── vite.config.js                   # Vite 构建配置
├── nginx-1.30.0/                        # Nginx（本地开发用）
│   └── nginx-1.30.0/
│       ├── conf/nginx.conf              # Nginx 配置
│       └── html/                    # 前端部署目录
└── pom.xml
```

## 环境要求

| 依赖 | 版本 | 说明 |
|------|------|------|
| JDK | 17+ | 后端运行环境 |
| Maven | 3.8+ | 后端构建（或使用项目自带的 mvnw） |
| Node.js | 18+ | 前端构建 |
| PostgreSQL | 14+ | 需安装 **pgvector** 扩展，用于向量存储 |
| Redis | 6+ | 会话记忆缓存 |

### 安装 pgvector 扩展

```sql
CREATE EXTENSION IF NOT EXISTS vector;
```

### 安装 Node.js 依赖

```bash
cd frontend
npm install
```

## 快速开始

### 1. 配置

在 `src/main/resources/application-local.yml` 中配置以下必填项：

```yaml
ai:
  dashscope:
    api-key: sk-xxxx          # DashScope API Key（必填）
    model: deepseek-v4-flash  # 可选，默认 deepseek-v3.2

search:
  api:
    key: xxxx                 # SearchAPI.io Key（必填）

amap:
  api:
    key: xxxx                 # 高德地图 API Key（必填）

# PostgreSQL（默认连接本地）
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/postgres
    username: postgres
    password: postgres

# Redis（默认连接本地）
  data:
    redis:
      host: localhost
      port: 6379
```

### 2. 启动后端

```bash
# 构建
mvn clean package -DskipTests

# 启动
java -jar target/travel-planner-backend-0.0.1-SNAPSHOT.jar
```

后端默认监听 `http://0.0.0.0:8080`。

首次启动会自动：
- 创建数据库表（用户表、聊天记录表、向量存储表）
- 加载知识库文档到向量存储（日志中可见加载进度）

### 3. 启动前端（开发模式）

```bash
cd frontend
npm run dev
```

访问 `http://localhost:3000`，修改代码自动热更新。

### 4. 生产部署

#### 后端部署

```bash
# 构建 jar
mvn clean package -DskipTests

# 上传到服务器
scp target/travel-planner-backend-0.0.1-SNAPSHOT.jar server:/opt/travel-planner/

# 启动（指定外部配置文件）
java -jar /opt/travel-planner/travel-planner-backend-0.0.1-SNAPSHOT.jar \
  --spring.config.location=/opt/travel-planner/application-prod.yml \
  > /opt/travel-planner/app.log 2>&1 &
```

#### 前端部署

```bash
# 构建
cd frontend && npm run build

# 上传 dist 到 Nginx 静态目录
scp -r dist/* server:/opt/travel-planner/html/
```

#### Nginx 配置要点

```nginx
server {
    listen 80;
    charset utf-8;

    # 前端静态资源
    location /assets/ {
        alias /opt/travel-planner/html/assets/;
        expires 30d;
        add_header Cache-Control "public, immutable";
    }

    location = /index.html {
        alias /opt/travel-planner/html/index.html;
    }

    # 后端代理（含 SPA 回退）
    location / {
        proxy_pass http://127.0.0.1:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;

        # SSE 流式响应必须关闭缓冲
        proxy_buffering off;
        proxy_cache off;
        proxy_read_timeout 600s;
    }
}
```

> 三个关键配置：`proxy_buffering off`（SSE 实时推送）、`proxy_read_timeout 600s`（智能体可能执行数分钟）、`proxy_cache off`（禁止缓存）。

## SSE 事件说明

智能体流式接口（`/agent/stream`）返回以下 SSE 事件：

| 事件类型 | 说明 | 前端处理 |
|----------|------|----------|
| 匿名消息（`[STATUS] ...`） | 执行进度 | 显示到步骤面板 |
| 匿名消息（其他文本） | 报告内容流式输出 | 追加到报告内容区域 |
| 命名事件 `excel` | Excel 文件路径 | 显示下载按钮 |
| 命名事件 `done` | 规划完成 | 关闭连接，结束 loading |
| 命名事件 `error` | 执行错误 | 显示错误信息 |

## API 文档

- Swagger UI：`http://localhost:8080/swagger-ui.html`
- OpenAPI JSON：`http://localhost:8080/v3/api-docs`
- 详细接口文档见：[API文档.md](API文档.md)

## License

MIT
