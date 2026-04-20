# TravelPlanner Reference

## Stack

- Backend: Spring Boot, Spring AI, Redis, PostgreSQL, pgvector
- Frontend: Vue 3, Vite, Element Plus, Axios
- Streaming: SSE via `EventSource`

## Startup Commands

Repo root:

```powershell
cmd /c mvnw.cmd spring-boot:run
```

Frontend:

```powershell
cd frontend
npm run dev
```

## API Reference

### AI Chat

`GET /api/ai/chat`

Query params:

- `message`
- `chatId`

Returns:

- Plain text string

### AI Chat Streaming

`GET /api/ai/chat/stream-sse`

Query params:

- `message`
- `chatId`

Returns:

- SSE text chunks

### Agent Execute

`POST /api/agent/execute`

Query params:

- `prompt`

Returns:

```json
{
  "status": "success",
  "result": "..."
}
```

### Agent Execute Advanced

`POST /api/agent/execute/advanced`

Body:

```json
{
  "prompt": "...",
  "sessionId": "...",
  "systemPrompt": "...",
  "maxSteps": 10
}
```

### Agent Streaming

`GET /api/agent/stream`

Query params:

- `prompt`

Returns:

- SSE text chunks

### RAG Chat

`GET /api/rag/chat`

Query params:

- `message`
- `chatId`

Returns:

- SSE text chunks

## Important Config

Backend context path:

- `server.servlet.context-path: /api`

Frontend proxy:

- `/api` -> `http://localhost:8083`

Database requirement for RAG:

- PostgreSQL on `localhost:5432`
- Username: `postgres`
- Password: `1234`
- `spring.ai.vectorstore.pgvector.enabled: true`

## Known Client Patterns

- Normalize backend responses before rendering because not all endpoints use the same shape.
- Render chat history from a stored message list, not directly from the current input field.
- Persist user-visible chat history in `localStorage` when continuity matters.
