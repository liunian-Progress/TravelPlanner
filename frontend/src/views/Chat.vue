<template>
  <div class="chat-page">
    <aside class="sidebar">
      <div class="sidebar-header">
        <h3>对话记录</h3>
        <button class="btn-new-chat" @click="startNewChat">+ 新对话</button>
      </div>
      <div class="session-list" v-if="sessions.length">
        <div
          v-for="s in sessions"
          :key="s.chatId"
          class="session-item"
          :class="{ active: activeChatId === s.chatId }"
          @click="selectSession(s.chatId)"
        >
          <div class="session-title">{{ s.title || s.chatId }}</div>
          <div class="session-meta">{{ s.messageCount }} 条消息</div>
        </div>
      </div>
      <div class="session-empty" v-else-if="!loadingSessions">
        <p>暂无对话记录</p>
        <p class="sub">开始新对话后将自动保存</p>
      </div>
      <div class="session-loading" v-else>
        <p>加载中...</p>
      </div>
    </aside>

    <div class="chat-main">
      <div class="chat-header">
        <div class="chat-header-info">
          <span class="chat-icon">&#128172;</span>
          <div>
            <div class="chat-title">{{ activeChatId ? 'AI 对话' : '新建对话' }}</div>
            <div class="chat-subtitle">流式响应 &middot; 记录自动保存7天</div>
          </div>
        </div>
      </div>

      <div class="chat-messages" ref="messagesContainer">
        <div v-if="messages.length === 0 && !streamLoading" class="empty-state">
          <span class="empty-icon">&#127793;</span>
          <p>开始一段新的旅行对话吧</p>
          <p class="empty-hint">试试问：北京三日游怎么安排？</p>
        </div>

        <div
          v-for="(msg, idx) in messages"
          :key="idx"
          class="message"
          :class="msg.role"
        >
          <div class="msg-avatar">{{ msg.role === 'user' ? '&#128100;' : '&#129302;' }}</div>
          <div class="msg-bubble">
            <div class="msg-content">{{ msg.content }}</div>
          </div>
        </div>

        <div v-if="streamLoading" class="message assistant">
          <div class="msg-avatar">&#129302;</div>
          <div class="msg-bubble">
            <div class="msg-content">
              {{ streamContent || '思考中...' }}
              <span class="cursor-blink" v-if="!streamContent">|</span>
            </div>
          </div>
        </div>
      </div>

      <div class="chat-input-area">
        <div class="input-row">
          <textarea
            v-model="inputText"
            class="chat-textarea"
            placeholder="输入你的旅行问题..."
            rows="1"
            @keydown.enter.exact.prevent="sendMessage"
            @input="autoResize"
            ref="textareaRef"
          ></textarea>
          <button
            class="btn-send"
            :disabled="!inputText.trim() || streamLoading"
            @click="sendMessage"
          >
            <span v-if="streamLoading">&#8987;</span>
            <span v-else>&uarr;</span>
          </button>
        </div>
        <button
          v-if="streamLoading"
          class="btn-stop"
          @click="stopStream"
        >停止生成</button>
      </div>
    </div>
  </div>
</template>

<script>
import { ref, onMounted, nextTick } from 'vue'
import { apiGet, buildSseUrl, createSessionId } from '../utils/api'
import { getToken } from '../utils/auth'

export default {
  name: 'Chat',
  setup() {
    const messages = ref([])
    const sessions = ref([])
    const activeChatId = ref('')
    const inputText = ref('')
    const streamLoading = ref(false)
    const streamContent = ref('')
    const loadingSessions = ref(false)
    const textareaRef = ref(null)
    const messagesContainer = ref(null)

    let eventSource = null
    let streamCompleted = false

    const scrollToBottom = () => {
      nextTick(() => {
        const el = messagesContainer.value
        if (el) el.scrollTop = el.scrollHeight
      })
    }

    const loadSessions = async () => {
      loadingSessions.value = true
      try {
        const res = await apiGet('/chat/sessions')
        if (res.code === 0 && res.data) {
          sessions.value = res.data
        }
      } catch (e) {
        console.warn('加载会话列表失败:', e)
      } finally {
        loadingSessions.value = false
      }
    }

    const loadHistory = async (chatId) => {
      try {
        const res = await apiGet(`/chat/history/${encodeURIComponent(chatId)}`)
        if (res.code === 0 && res.data) {
          messages.value = res.data
          scrollToBottom()
        }
      } catch (e) {
        console.warn('加载聊天记录失败:', e)
      }
    }

    const selectSession = (chatId) => {
      if (streamLoading.value) return
      activeChatId.value = chatId
      messages.value = []
      loadHistory(chatId)
    }

    const startNewChat = () => {
      if (streamLoading.value) return
      closeEventSource()
      activeChatId.value = ''
      messages.value = []
      inputText.value = ''
      loadSessions()
    }

    const closeEventSource = () => {
      if (eventSource) {
        eventSource.close()
        eventSource = null
      }
    }

    const stopStream = () => {
      closeEventSource()
      streamLoading.value = false
      loadSessions()
    }

    const finalizeAssistantMessage = () => {
      streamLoading.value = false
      if (streamContent.value) {
        messages.value.push({ role: 'assistant', content: streamContent.value })
      }
      streamContent.value = ''
      loadSessions()
      scrollToBottom()
    }

    const sendMessage = async () => {
      const text = inputText.value.trim()
      if (!text || streamLoading.value) return

      const chatId = activeChatId.value || createSessionId('chat')
      if (!activeChatId.value) {
        activeChatId.value = chatId
      }

      messages.value.push({ role: 'user', content: text })
      inputText.value = ''
      if (textareaRef.value) {
        textareaRef.value.style.height = 'auto'
      }
      scrollToBottom()

      streamLoading.value = true
      streamContent.value = ''
      streamCompleted = false

      closeEventSource()

      const token = getToken()
      const url = buildSseUrl('/ai/chat/stream-sse', {
        message: text,
        chatId
      })
      const finalUrl = token ? `${url}&token=${encodeURIComponent(token)}` : url
      eventSource = new EventSource(finalUrl)

      eventSource.onmessage = (event) => {
        streamContent.value += event.data
      }

      eventSource.addEventListener('done', () => {
        streamCompleted = true
        closeEventSource()
        finalizeAssistantMessage()
      })

      eventSource.addEventListener('error', (event) => {
        streamCompleted = true
        closeEventSource()
        if (event.data) {
          console.warn('流式响应错误:', event.data)
        }
        finalizeAssistantMessage()
      })

      eventSource.onerror = () => {
        closeEventSource()
        if (!streamCompleted) {
          finalizeAssistantMessage()
        }
      }
    }

    const autoResize = () => {
      const el = textareaRef.value
      if (el) {
        el.style.height = 'auto'
        el.style.height = Math.min(el.scrollHeight, 150) + 'px'
      }
    }

    onMounted(() => {
      loadSessions()
    })

    return {
      messages, sessions, activeChatId, inputText,
      streamLoading, streamContent, loadingSessions,
      textareaRef, messagesContainer,
      selectSession, startNewChat, sendMessage, stopStream, autoResize
    }
  }
}
</script>

<style scoped>
.chat-page {
  display: flex;
  height: calc(100vh - 108px);
  background: linear-gradient(175deg, #f5f0e8 0%, #ede4d8 50%, #e8ddd0 100%);
}

.sidebar {
  width: 280px;
  flex-shrink: 0;
  background: rgba(255, 255, 255, 0.78);
  backdrop-filter: blur(16px);
  border-right: 1px solid rgba(45, 106, 79, 0.1);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.sidebar-header {
  padding: 20px;
  border-bottom: 1px solid rgba(45, 106, 79, 0.08);
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.sidebar-header h3 {
  font-size: 15px;
  font-weight: 800;
  color: #1b3a2d;
}

.btn-new-chat {
  padding: 10px 16px;
  background: linear-gradient(135deg, #2d6a4f, #40916c);
  color: #fff;
  border: none;
  border-radius: 50px;
  font-size: 14px;
  font-weight: 700;
  cursor: pointer;
  transition: all 0.35s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.btn-new-chat:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(45, 106, 79, 0.3);
}

.session-list {
  flex: 1;
  overflow-y: auto;
  padding: 8px;
}

.session-item {
  padding: 12px 14px;
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.25s ease;
  margin-bottom: 4px;
}

.session-item:hover {
  background: rgba(45, 106, 79, 0.05);
}

.session-item.active {
  background: rgba(45, 106, 79, 0.1);
}

.session-title {
  font-size: 13px;
  font-weight: 600;
  color: #1b3a2d;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.session-meta {
  font-size: 11px;
  color: #5c7a68;
  margin-top: 4px;
}

.session-empty, .session-loading {
  padding: 40px 20px;
  text-align: center;
  color: #5c7a68;
  font-size: 13px;
}

.session-empty .sub {
  margin-top: 8px;
  font-size: 12px;
}

.chat-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.chat-header {
  padding: 16px 24px;
  border-bottom: 1px solid rgba(45, 106, 79, 0.1);
  background: rgba(255, 255, 255, 0.65);
}

.chat-header-info {
  display: flex;
  align-items: center;
  gap: 12px;
}

.chat-icon {
  font-size: 22px;
}

.chat-title {
  font-size: 15px;
  font-weight: 700;
  color: #1b3a2d;
}

.chat-subtitle {
  font-size: 12px;
  color: #5c7a68;
  margin-top: 2px;
}

.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 24px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.empty-state {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #5c7a68;
}

.empty-icon { font-size: 48px; margin-bottom: 16px; }
.empty-state p { font-size: 15px; margin: 0; }
.empty-hint { margin-top: 8px !important; font-size: 13px !important; color: #b0b8a8; }

.message {
  display: flex;
  gap: 10px;
  max-width: 80%;
}

.message.user {
  align-self: flex-end;
  flex-direction: row-reverse;
}

.message.assistant {
  align-self: flex-start;
}

.msg-avatar {
  width: 34px;
  height: 34px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 15px;
  flex-shrink: 0;
}

.message.user .msg-avatar { background: rgba(45, 106, 79, 0.12); }
.message.assistant .msg-avatar { background: rgba(127, 85, 57, 0.12); }

.msg-bubble {
  padding: 12px 16px;
  border-radius: 16px;
  font-size: 14px;
  line-height: 1.65;
}

.message.user .msg-bubble {
  background: linear-gradient(135deg, #2d6a4f, #40916c);
  color: #fff;
  border-bottom-right-radius: 4px;
}

.message.assistant .msg-bubble {
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(10px);
  border: 1px solid rgba(45, 106, 79, 0.1);
  color: #1b3a2d;
  border-bottom-left-radius: 4px;
}

.msg-content { white-space: pre-wrap; word-break: break-word; }

.cursor-blink { animation: blink 1s step-end infinite; }
@keyframes blink { 50% { opacity: 0; } }

.chat-input-area {
  padding: 16px 24px 20px;
  border-top: 1px solid rgba(45, 106, 79, 0.1);
  background: rgba(255, 255, 255, 0.65);
}

.input-row { display: flex; gap: 10px; align-items: flex-end; }

.chat-textarea {
  flex: 1;
  padding: 12px 16px;
  border: 1.5px solid rgba(45, 106, 79, 0.15);
  border-radius: 14px;
  font-size: 14px;
  font-family: inherit;
  resize: none;
  outline: none;
  transition: all 0.35s cubic-bezier(0.34, 1.56, 0.64, 1);
  max-height: 150px;
  line-height: 1.5;
  background: rgba(245, 240, 232, 0.4);
  color: #1b3a2d;
}

.chat-textarea:focus {
  border-color: #2d6a4f;
  box-shadow: 0 0 0 3px rgba(45, 106, 79, 0.08);
  background: #fff;
}

.btn-send {
  width: 42px; height: 42px;
  border-radius: 12px;
  border: none;
  background: linear-gradient(135deg, #2d6a4f, #40916c);
  color: #fff;
  font-size: 18px;
  cursor: pointer;
  transition: all 0.35s cubic-bezier(0.34, 1.56, 0.64, 1);
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
}

.btn-send:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(45, 106, 79, 0.35);
}

.btn-send:disabled { opacity: 0.5; cursor: not-allowed; }

.btn-stop {
  margin-top: 10px;
  padding: 8px 20px;
  border: 1.5px solid rgba(45, 106, 79, 0.2);
  border-radius: 8px;
  background: rgba(45, 106, 79, 0.05);
  color: #2d6a4f;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.35s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.btn-stop:hover { background: rgba(45, 106, 79, 0.1); }

@media (max-width: 768px) {
  .sidebar { display: none; }
  .message { max-width: 90%; }
}
</style>
