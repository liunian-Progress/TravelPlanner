<template>
  <div class="chat">
    <div class="container">
      <div class="page-header">
        <h1>AI聊天</h1>
        <p>与AI助手进行实时对话，获取旅游建议和信息</p>
      </div>
      
      <!-- 同步聊天 -->
      <el-card class="card glass-card animate__animated animate__fadeIn">
        <template #header>
          <div class="card-header">
            <el-icon><ChatLineSquare /></el-icon>
            <span>同步聊天</span>
          </div>
        </template>
        <el-form :model="chatForm" label-width="80px" class="chat-form">
          <el-form-item label="聊天内容">
            <el-input
              v-model="chatForm.message"
              type="textarea"
              rows="4"
              placeholder="请输入您的消息"
              :class="{ 'is-focused': chatForm.message }"
            ></el-input>
          </el-form-item>
          <el-form-item label="会话ID">
            <el-input 
              v-model="chatForm.chatId" 
              placeholder="请输入会话ID"
              :class="{ 'is-focused': chatForm.chatId }"
            ></el-input>
          </el-form-item>
          <el-form-item>
            <el-button
              type="primary"
              @click="sendChatMessage"
              :loading="loading.chat"
              class="submit-button"
            >
              发送消息
            </el-button>
          </el-form-item>
        </el-form>
        <div v-if="syncMessages.length" class="chat-container">
          <template v-for="(item, index) in syncMessages" :key="index">
            <div class="chat-message user-message">
              <div class="message-avatar">
                <el-icon><User /></el-icon>
              </div>
              <div class="message-content">
                <p>{{ item.user }}</p>
              </div>
            </div>
            <div class="chat-message ai-message">
              <div class="message-avatar">
                <el-icon><ChatDotRound /></el-icon>
              </div>
              <div class="message-content">
                <p class="result-text">{{ item.ai }}</p>
              </div>
            </div>
          </template>
        </div>
      </el-card>
      
      <!-- 流式聊天 -->
      <el-card class="card glass-card animate__animated animate__fadeIn" style="margin-top: 30px;">
        <template #header>
          <div class="card-header">
            <el-icon><RefreshLeft /></el-icon>
            <span>流式聊天</span>
          </div>
        </template>
        <el-form :model="streamChatForm" label-width="80px" class="chat-form">
          <el-form-item label="聊天内容">
            <el-input
              v-model="streamChatForm.message"
              type="textarea"
              rows="4"
              placeholder="请输入您的消息"
              :class="{ 'is-focused': streamChatForm.message }"
            ></el-input>
          </el-form-item>
          <el-form-item label="会话ID">
            <el-input 
              v-model="streamChatForm.chatId" 
              placeholder="请输入会话ID"
              :class="{ 'is-focused': streamChatForm.chatId }"
            ></el-input>
          </el-form-item>
          <el-form-item>
            <div class="button-row">
            <el-button 
              type="primary" 
              @click="sendStreamChatMessage" 
              :loading="loading.streamChat"
              class="submit-button"
            >
              发送消息（流式）
            </el-button>
            <el-button 
              @click="stopStreamChat" 
              v-if="chatEventSource"
              class="stop-button"
            >
              停止流式连接
            </el-button>
            </div>
          </el-form-item>
        </el-form>
        <div v-if="loading.streamChat" class="stream-tip">
          AI 正在持续返回内容，请稍候...
        </div>
        <div v-if="streamMessages.length" class="chat-container">
          <template v-for="(item, index) in streamMessages" :key="index">
            <div class="chat-message user-message">
              <div class="message-avatar">
                <el-icon><User /></el-icon>
              </div>
              <div class="message-content">
                <p>{{ item.user }}</p>
              </div>
            </div>
            <div class="chat-message ai-message">
              <div class="message-avatar">
                <el-icon><ChatDotRound /></el-icon>
              </div>
              <div class="message-content">
                <p class="result-text">{{ item.ai }}</p>
              </div>
            </div>
          </template>
        </div>
      </el-card>
    </div>
  </div>
</template>

<script>
import { ref, reactive, watch, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import axios from 'axios'
import { ChatLineSquare, RefreshLeft, User, ChatDotRound } from '@element-plus/icons-vue'
import { buildSseUrl, createSessionId, normalizeApiResponse } from '../utils/api'

export default {
  name: 'Chat',
  components: {
    ChatLineSquare,
    RefreshLeft,
    User,
    ChatDotRound
  },
  setup() {
    // localStorage key：保存 AI 聊天的全部历史
    const STORAGE_KEY = 'travel_planner_chat_history_v1'

    // 表单数据
    const chatForm = reactive({
      message: '',
      chatId: ''
    })
    
    const streamChatForm = reactive({
      message: '',
      chatId: ''
    })
    
    // 加载状态
    const loading = reactive({
      chat: false,
      streamChat: false
    })
    
    // 聊天记录：发送后清空输入框，但历史内容保留在这里
    const syncMessages = ref([]) // [{ user: string, ai: string }]
    const streamMessages = ref([]) // [{ user: string, ai: string }]

    // 流式过程临时累计（同时同步更新 streamMessages 最后一条的 ai）
    const streamChatResult = ref('')
    const currentStreamIndex = ref(-1)
    
    // 事件源对象
    const chatEventSource = ref(null)

    // --- 持久化：加载历史 & 保存历史 ---
    const hydrateChatHistory = () => {
      try {
        const raw = localStorage.getItem(STORAGE_KEY)
        if (!raw) return

        const parsed = JSON.parse(raw)
        if (parsed && Array.isArray(parsed.syncMessages)) {
          syncMessages.value = parsed.syncMessages
        }
        if (parsed && Array.isArray(parsed.streamMessages)) {
          streamMessages.value = parsed.streamMessages
        }
      } catch (e) {
        // 不影响正常使用
        console.warn('读取聊天历史失败：', e)
      }
    }

    let persistTimer = null
    const schedulePersistChatHistory = () => {
      if (persistTimer) clearTimeout(persistTimer)
      persistTimer = setTimeout(() => {
        try {
          localStorage.setItem(
            STORAGE_KEY,
            JSON.stringify({
              syncMessages: syncMessages.value,
              streamMessages: streamMessages.value
            })
          )
        } catch (e) {
          console.warn('保存聊天历史失败：', e)
        }
      }, 500)
    }

    onMounted(() => {
      hydrateChatHistory()
    })

    // 深度监听数组变化（发送/流式追加都会触发）
    watch(syncMessages, schedulePersistChatHistory, { deep: true })
    watch(streamMessages, schedulePersistChatHistory, { deep: true })
    
    // 发送聊天消息
    const sendChatMessage = async () => {
      if (!chatForm.message) {
        ElMessage.warning('请输入消息内容')
        return
      }

      const userText = chatForm.message
      
      // 如果没有会话ID，生成一个默认的
      const chatId = chatForm.chatId || createSessionId('chat')
      chatForm.chatId = chatId
      
      loading.chat = true
      try {
        const response = await axios.get('/api/ai/chat', {
          params: {
            message: userText,
            chatId: chatId
          }
        })
        
        const normalized = normalizeApiResponse(response.data)

        if (normalized.success) {
          syncMessages.value.push({
            user: userText,
            ai: normalized.content
          })
          ElMessage.success(normalized.message || '消息发送成功')

          // 清空输入框，避免影响下一次输入
          chatForm.message = ''
        } else {
          ElMessage.error(`消息发送失败: ${normalized.message}`)
        }
      } catch (error) {
        ElMessage.error(`请求失败: ${error.message}`)
      } finally {
        loading.chat = false
      }
    }
    
    // 发送流式聊天消息
    const sendStreamChatMessage = () => {
      if (!streamChatForm.message) {
        ElMessage.warning('请输入消息内容')
        return
      }

      const userText = streamChatForm.message
      
      // 如果没有会话ID，生成一个默认的
      const chatId = streamChatForm.chatId || createSessionId('chat')
      streamChatForm.chatId = chatId
      
      loading.streamChat = true
      streamChatResult.value = ''

      // 写入历史记录，并在流式回调里持续填充 ai 字段
      streamMessages.value.push({
        user: userText,
        ai: ''
      })
      currentStreamIndex.value = streamMessages.value.length - 1

      // 清空输入框，避免影响下一次输入
      streamChatForm.message = ''
      
      // 关闭之前的连接
      if (chatEventSource.value) {
        chatEventSource.value.close()
      }
      
      // 创建新的EventSource连接
      chatEventSource.value = new EventSource(
        buildSseUrl('/api/ai/chat/stream-sse', {
          message: userText,
          chatId
        })
      )
      
      chatEventSource.value.onmessage = function(event) {
        streamChatResult.value += event.data

        if (currentStreamIndex.value >= 0) {
          streamMessages.value[currentStreamIndex.value].ai = streamChatResult.value
        }
      }
      
      chatEventSource.value.onerror = function(error) {
        console.error('流式请求错误:', error)
        chatEventSource.value.close()
        chatEventSource.value = null
        loading.streamChat = false
      }
      
      chatEventSource.value.onopen = function() {
        loading.streamChat = false
      }
    }
    
    // 停止聊天流式连接
    const stopStreamChat = () => {
      if (chatEventSource.value) {
        chatEventSource.value.close()
        chatEventSource.value = null
        ElMessage.success('流式连接已关闭')
      }
    }
    
    return {
      chatForm,
      streamChatForm,
      loading,
      streamChatResult,
      syncMessages,
      streamMessages,
      chatEventSource,
      sendChatMessage,
      sendStreamChatMessage,
      stopStreamChat
    }
  }
}
</script>

<style scoped>
.chat {
  padding: 48px 0 72px;
  min-height: 100vh;
  background:
    radial-gradient(circle at top, rgba(64, 158, 255, 0.16), transparent 38%),
    linear-gradient(180deg, #f5f9ff 0%, #eef3fb 100%);
}

.container {
  width: 100%;
  max-width: 1000px;
  margin: 0 auto;
  padding: 0 20px;
}

.page-header {
  text-align: center;
  margin-bottom: 32px;
}

.page-header h1 {
  font-size: 36px;
  color: #303133;
  margin-bottom: 10px;
}

.page-header p {
  font-size: 16px;
  color: #5f6b7a;
}

.card {
  border-radius: 24px;
  border: 1px solid rgba(255, 255, 255, 0.65);
  box-shadow: 0 20px 40px rgba(31, 45, 61, 0.08);
  overflow: hidden;
  transition: all 0.3s ease;
}

.glass-card {
  backdrop-filter: blur(16px);
  background: rgba(255, 255, 255, 0.88);
}

.card:hover {
  transform: translateY(-3px);
  box-shadow: 0 24px 48px rgba(31, 45, 61, 0.12);
}

.card-header {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 18px;
  font-weight: 600;
  color: #303133;
}

.is-focused {
  border-color: #409EFF !important;
  box-shadow: 0 0 0 2px rgba(64, 158, 255, 0.2) !important;
}

.submit-button {
  width: 100%;
  font-size: 16px;
  padding: 12px;
  min-height: 44px;
}

.stop-button {
  min-height: 44px;
}

.button-row {
  display: flex;
  width: 100%;
  gap: 12px;
}

.button-row .el-button {
  flex: 1;
}

.chat-form :deep(.el-textarea__inner),
.chat-form :deep(.el-input__wrapper) {
  border-radius: 16px;
  box-shadow: none;
}

.stream-tip {
  margin-top: 8px;
  padding: 12px 16px;
  border-radius: 14px;
  background: rgba(64, 158, 255, 0.08);
  color: #2b5aac;
  font-size: 14px;
}

.chat-container {
  margin-top: 30px;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.chat-message {
  display: flex;
  gap: 15px;
  align-items: flex-start;
}

.user-message {
  flex-direction: row-reverse;
}

.message-avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.user-message .message-avatar {
  background-color: #409EFF;
  color: white;
}

.ai-message .message-avatar {
  background-color: #67C23A;
  color: white;
}

.message-content {
  flex: 1;
  max-width: 80%;
  padding: 15px;
  border-radius: 18px;
  line-height: 1.6;
}

.user-message .message-content {
  background-color: #409EFF;
  color: white;
  border-bottom-right-radius: 4px;
}

.ai-message .message-content {
  background-color: #f5f7fa;
  color: #303133;
  border-bottom-left-radius: 4px;
}

.message-content p {
  margin: 0;
  font-family: 'Microsoft YaHei', Arial, sans-serif;
}

.result-text {
  white-space: pre-wrap;
  word-break: break-word;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .chat {
    padding: 28px 0 48px;
  }

  .page-header h1 {
    font-size: 28px;
  }
  
  .card {
    margin-bottom: 20px;
  }
  
  .submit-button {
    font-size: 14px;
    padding: 10px;
  }

  .button-row {
    flex-direction: column;
  }
  
  .message-content {
    max-width: 90%;
  }
}
</style>