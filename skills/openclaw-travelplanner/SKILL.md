---
name: openclaw-travelplanner
description: Operate and integrate the TravelPlanner system. Use when working in this repository or when OpenClaw needs to start the frontend/backend, call TravelPlanner APIs, debug AI chat or RAG behavior, handle SSE streaming, or troubleshoot PostgreSQL pgvector issues in the travel planning assistant.
---

# OpenClaw TravelPlanner

Use this skill when OpenClaw needs to work with the TravelPlanner app end to end.

## Quick Start

Start backend from the repo root:

```powershell
cmd /c mvnw.cmd spring-boot:run
```

Start frontend from `frontend/`:

```powershell
npm run dev
```

Default URLs:

- Frontend: `http://localhost:3000`
- Backend base: `http://localhost:8083/api`

## Runtime Rules

Follow these conventions:

- Treat the backend as the source of truth for response formats.
- Keep the frontend on `/api/*`; Vite proxies `/api` to `http://localhost:8083`.
- Use `chatId`/`sessionId` consistently when continuing a conversation.
- Expect synchronous endpoints and SSE endpoints to have different response handling.
- If RAG fails with SQL syntax around `<=>`, verify PostgreSQL is running and `pgvector` is enabled; H2 is not valid for pgvector queries.

## API Workflow

Choose the endpoint by task:

- General agent execution: `POST /api/agent/execute`
- Advanced agent execution: `POST /api/agent/execute/advanced`
- Agent streaming: `GET /api/agent/stream`
- Plain AI chat: `GET /api/ai/chat`
- AI chat streaming: `GET /api/ai/chat/stream-sse`
- RAG knowledge chat: `GET /api/rag/chat`

## Response Handling

Handle responses with these shapes:

- `GET /api/ai/chat`: plain string body
- `POST /api/agent/execute` and `/execute/advanced`: object with fields like `status`, `result`, `message`
- SSE endpoints: append each `event.data` chunk to the current response buffer

If building or fixing a client:

1. Normalize plain string responses and object responses before rendering.
2. For SSE, create the history item first, then append chunks into the last assistant message.
3. Clear the input box after submit, but preserve message history separately.

## Known Project Constraints

- Backend is Spring Boot + Spring AI.
- RAG uses PostgreSQL + pgvector, not H2.
- Current backend config expects PostgreSQL credentials from `src/main/resources/application.yml`.
- Frontend is Vue 3 + Vite + Element Plus.
- Chat history persistence currently uses `localStorage`.

## Troubleshooting

If the frontend shows no response:

1. Check whether the endpoint returns a plain string or an object.
2. Confirm Vite proxy still points `/api` to `http://localhost:8083`.
3. Confirm the backend is running on port `8083`.

If RAG fails:

1. Check PostgreSQL connection settings.
2. Confirm the `pgvector` extension and `vector_store` table exist.
3. Recheck that the app is not pointed at H2.

If streaming fails:

1. Confirm the frontend uses `EventSource`.
2. Confirm the backend endpoint is an SSE endpoint.
3. Close any previous `EventSource` before opening a new one.

## Additional Resource

Read [reference.md](reference.md) for endpoint shapes, startup commands, and backend configuration details before making non-trivial integrations or debugging API issues.
