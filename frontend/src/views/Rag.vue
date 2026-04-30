<template>
  <div class="rag">
    <div class="page-header">
      <h1>知识库问答</h1>
      <p>RAG 增强检索，基于旅行知识库精准回答你的问题</p>
    </div>

    <div class="rag-layout">
      <div class="card main-card">
        <div class="card-header">
          <span class="card-icon">&#128218;</span>
          <span>流式知识库问答</span>
        </div>
        <div class="card-body">
          <div class="field">
            <label>问题</label>
            <textarea
              v-model="form.message"
              placeholder="请输入您的问题，例如：北京有哪些景点？"
              rows="3"
            ></textarea>
          </div>
          <div class="field">
            <label>会话ID</label>
            <input v-model="form.chatId" placeholder="自动生成或手动输入" />
          </div>
          <div class="btn-row">
            <button class="btn" :disabled="loading" @click="sendRagMessage">
              {{ loading ? '查询中...' : '发送问题' }}
            </button>
            <button v-if="loading" class="btn btn-outline" @click="stopStream">
              停止
            </button>
          </div>
          <div v-if="result" class="result-box">
            <div class="qa-item">
              <div class="qa-label">&#128221; 你的问题</div>
              <p class="qa-text">{{ form.message }}</p>
            </div>
            <div class="qa-item">
              <div class="qa-label">&#128161; 回答</div>
              <p class="qa-text">{{ result }}</p>
            </div>
          </div>
        </div>
      </div>

      <div class="card faq-card">
        <div class="card-header">
          <span class="card-icon">&#10067;</span>
          <span>常见问题</span>
        </div>
        <div class="faq-list">
          <div
            v-for="(faq, idx) in faqs"
            :key="idx"
            class="faq-item"
            @click="form.message = faq"
          >
            <span class="faq-arrow">&rarr;</span>
            <span>{{ faq }}</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import { ref, reactive } from 'vue'
import { buildSseUrl, createSessionId } from '../utils/api'
import { getToken } from '../utils/auth'

export default {
  name: 'Rag',
  setup() {
    const form = reactive({ message: '', chatId: '' })
    const loading = ref(false)
    const result = ref('')

    let eventSource = null

    const faqs = [
      '北京有哪些著名景点？',
      '上海的美食推荐有哪些？',
      '广州的交通如何？',
      '成都的旅游最佳时间是什么时候？',
      '杭州有哪些值得去的地方？'
    ]

    const sendRagMessage = () => {
      if (!form.message) return
      const chatId = form.chatId || createSessionId('rag')
      form.chatId = chatId
      loading.value = true
      result.value = ''

      if (eventSource) eventSource.close()
      const token = getToken()
      const url = buildSseUrl('/rag/chat', { message: form.message, chatId })
      const finalUrl = token ? `${url}&token=${encodeURIComponent(token)}` : url
      eventSource = new EventSource(finalUrl)

      eventSource.onmessage = (event) => { result.value += event.data }
      eventSource.onerror = () => {
        eventSource?.close()
        eventSource = null
        loading.value = false
      }
    }

    const stopStream = () => {
      eventSource?.close()
      eventSource = null
      loading.value = false
    }

    return { form, loading, result, faqs, sendRagMessage, stopStream }
  }
}
</script>

<style scoped>
.rag {
  max-width: 900px;
  margin: 0 auto;
  padding: 56px 24px 80px;
}

.page-header {
  text-align: center;
  margin-bottom: 48px;
}

.page-header h1 {
  font-size: 42px;
  font-weight: 800;
  color: #1b3a2d;
  margin-bottom: 12px;
}

.page-header p {
  color: #5c7a68;
  font-size: 16px;
  max-width: 480px;
  margin: 0 auto;
}

.rag-layout {
  display: grid;
  grid-template-columns: 1fr 300px;
  gap: 24px;
  align-items: start;
}

.card {
  background: rgba(255, 255, 255, 0.84);
  backdrop-filter: blur(18px);
  border-radius: 24px;
  border: 1.5px solid rgba(45, 106, 79, 0.1);
  overflow: hidden;
  transition: all 0.45s cubic-bezier(0.34, 1.56, 0.64, 1);
  box-shadow: 0 8px 32px rgba(27, 58, 45, 0.05);
}

.card:hover {
  transform: translateY(-4px);
  box-shadow: 0 18px 48px rgba(27, 58, 45, 0.08);
}

.card-header {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 20px 24px;
  background: rgba(45, 106, 79, 0.05);
  border-bottom: 1px solid rgba(45, 106, 79, 0.08);
  font-weight: 700;
  font-size: 15px;
  color: #1b3a2d;
}

.card-icon { font-size: 18px; }

.card-body {
  padding: 24px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.field { display: flex; flex-direction: column; gap: 6px; }

.field label {
  font-size: 13px;
  font-weight: 600;
  color: #1b3a2d;
}

.field textarea, .field input {
  padding: 12px 16px;
  border: 1.5px solid rgba(45, 106, 79, 0.15);
  border-radius: 12px;
  font-size: 14px;
  font-family: inherit;
  outline: none;
  resize: vertical;
  transition: all 0.35s cubic-bezier(0.34, 1.56, 0.64, 1);
  background: rgba(245, 240, 232, 0.35);
  color: #1b3a2d;
}

.field textarea:focus, .field input:focus {
  border-color: #2d6a4f;
  box-shadow: 0 0 0 3px rgba(45, 106, 79, 0.07);
  background: #fff;
}

.btn {
  padding: 12px 28px;
  background: linear-gradient(135deg, #2d6a4f, #40916c);
  color: #fff;
  border: none;
  border-radius: 50px;
  font-size: 14px;
  font-weight: 700;
  cursor: pointer;
  transition: all 0.35s cubic-bezier(0.34, 1.56, 0.64, 1);
  box-shadow: 0 6px 20px rgba(45, 106, 79, 0.2);
}

.btn:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow: 0 12px 28px rgba(45, 106, 79, 0.3);
}

.btn:disabled { opacity: 0.6; cursor: not-allowed; }

.btn-outline {
  background: rgba(255, 255, 255, 0.8);
  color: #2d6a4f;
  border: 1.5px solid rgba(45, 106, 79, 0.2);
  box-shadow: none;
}

.btn-outline:hover:not(:disabled) {
  background: rgba(45, 106, 79, 0.05);
  box-shadow: none;
}

.btn-row { display: flex; gap: 12px; }

.result-box {
  background: rgba(245, 240, 232, 0.4);
  border-radius: 16px;
  padding: 20px;
  border: 1px solid rgba(45, 106, 79, 0.08);
}

.qa-item { margin-bottom: 16px; }
.qa-item:last-child { margin-bottom: 0; }

.qa-label {
  font-size: 11px;
  font-weight: 700;
  color: #2d6a4f;
  margin-bottom: 8px;
  text-transform: uppercase;
  letter-spacing: 1px;
}

.qa-text {
  font-size: 14px;
  color: #1b3a2d;
  line-height: 1.7;
  white-space: pre-wrap;
  word-break: break-word;
}

.faq-list {
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.faq-item {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  padding: 12px 14px;
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.25s ease;
  font-size: 14px;
  color: #5c7a68;
}

.faq-item:hover {
  background: rgba(45, 106, 79, 0.05);
  color: #2d6a4f;
}

.faq-arrow {
  color: #2d6a4f;
  flex-shrink: 0;
  margin-top: 1px;
}

@media (max-width: 768px) {
  .rag-layout { grid-template-columns: 1fr; }
}
</style>
