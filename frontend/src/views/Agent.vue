<template>
  <div class="agent-page">
    <section class="agent-hero">
      <div class="hero-decoration"></div>
      <h1>智能行程规划</h1>
      <p>输入你的旅行需求，AI 自主搜集火车票、酒店、景点信息，为你生成完整的旅行方案</p>
    </section>

    <div class="agent-main">
      <div class="input-card">
        <div class="input-wrapper">
          <textarea
            v-model="prompt"
            class="agent-textarea"
            placeholder="例如：从济南出发去苏州，明天出发，玩3天，2人，预算2000元"
            rows="3"
            @keydown.ctrl.enter="executeStream"
            :disabled="loading"
          ></textarea>
          <div class="input-actions">
            <div class="quick-prompts">
              <span
                v-for="qp in quickPrompts"
                :key="qp"
                class="quick-tag"
                @click="prompt = qp"
              >{{ qp }}</span>
            </div>
            <button
              class="btn-execute"
              :disabled="!prompt.trim() || loading"
              @click="executeStream"
            >
              <span v-if="!loading" class="btn-icon">&#9654;</span>
              <span v-if="loading" class="btn-icon spinning">&#9699;</span>
              {{ loading ? '规划中...' : '开始规划' }}
            </button>
          </div>
        </div>
      </div>

      <div v-if="loading || planText || steps.length" class="result-area">
        <div v-if="steps.length" class="steps-panel">
          <div class="steps-header">
            <span class="steps-icon">&#9881;</span>
            <span>执行进度</span>
            <span class="steps-count">{{ steps.length }} 步</span>
          </div>
          <div class="steps-list">
            <div
              v-for="(s, i) in steps"
              :key="i"
              class="step-item"
              :class="{ active: i === steps.length - 1 && loading }"
            >
              <span class="step-dot" :class="{ done: !loading || i < steps.length - 1 }"></span>
              <span class="step-text">{{ s }}</span>
            </div>
          </div>
          <div v-if="loading" class="steps-loading">
            <span class="loading-dots">正在调用 AI 工具</span>
          </div>
        </div>

        <div v-if="planText" class="plan-panel">
          <div class="plan-header">
            <span class="plan-icon">&#9733;</span>
            <span>旅行规划方案</span>
            <button v-if="excelPath" class="btn-download" @click="downloadExcel">
              &#8615; 下载 Excel 行程表
            </button>
          </div>
          <div class="plan-content" ref="planContent">
            <div v-for="(block, i) in planBlocks" :key="i" class="plan-block">
              <h3 v-if="block.heading" class="block-heading">{{ block.heading }}</h3>
              <div v-for="(line, j) in block.lines" :key="j" class="block-line" v-html="line"></div>
            </div>
          </div>
        </div>

        <div v-if="errorMsg" class="error-panel">
          <span class="error-icon">&#9888;</span>
          <span>{{ errorMsg }}</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import { ref, computed, nextTick, onBeforeUnmount } from 'vue'
import { buildSseUrl } from '../utils/api'
import { getToken } from '../utils/auth'

export default {
  name: 'Agent',
  setup() {
    const prompt = ref('')
    const loading = ref(false)
    const planText = ref('')
    const excelPath = ref('')
    const errorMsg = ref('')
    const steps = ref([])
    const planContent = ref(null)

    let eventSource = null

    const quickPrompts = [
      '从济南出发去苏州，明天出发，玩3天，2人，预算2000元',
      '从北京出发去上海，周五出发，玩2天，1人，预算1500元',
      '从杭州出发去成都，下周一出发，玩4天，3人，预算4000元'
    ]

    const executeStream = () => {
      if (!prompt.value.trim() || loading.value) return

      loading.value = true
      planText.value = ''
      excelPath.value = ''
      errorMsg.value = ''
      steps.value = []

      if (eventSource) eventSource.close()

      const token = getToken()
      const url = buildSseUrl('/agent/stream', { prompt: prompt.value.trim() })
      const finalUrl = token ? `${url}&token=${encodeURIComponent(token)}` : url
      eventSource = new EventSource(finalUrl)

      eventSource.onmessage = (event) => {
        const data = event.data
        if (data.startsWith('[STATUS]')) {
          const status = data.replace('[STATUS] ', '').trim()
          if (status) {
            steps.value.push(status)
            nextTick(() => {
              if (planContent.value) {
                planContent.value.parentElement.scrollTop = planContent.value.parentElement.scrollHeight
              }
            })
          }
        } else if (data === '[DONE]') {
          // done 事件由 addEventListener 处理
        } else {
          planText.value += data
        }
      }

      eventSource.addEventListener('excel', (event) => {
        if (event.data) excelPath.value = event.data.trim()
      })

      eventSource.addEventListener('done', () => {
        closeConnection()
        loading.value = false
        if (!planText.value) {
          errorMsg.value = '规划完成但未获取到结果文本，请重试'
        }
      })

      eventSource.addEventListener('error', (event) => {
        closeConnection()
        loading.value = false
        if (event.data) {
          errorMsg.value = event.data
        } else if (!planText.value) {
          errorMsg.value = '规划请求失败，请检查网络后重试'
        }
      })

      eventSource.onerror = () => {
        closeConnection()
        loading.value = false
        if (!planText.value) {
          errorMsg.value = '连接中断，请重试'
        }
      }
    }

    const closeConnection = () => {
      if (eventSource) {
        eventSource.close()
        eventSource = null
      }
    }

    const downloadExcel = () => {
      if (excelPath.value) {
        // 路径格式: D:\...\tmp\excel\itinerary.xlsx → /api/files/excel/itinerary.xlsx
        const path = excelPath.value.replace(/\\/g, '/')
        const idx = path.indexOf('/tmp/')
        const rel = idx >= 0 ? path.substring(idx + 5) : path.split('/').pop()
        window.open('/api/files/' + rel, '_blank')
      }
    }

    const planBlocks = computed(() => {
      if (!planText.value) return []
      const text = planText.value
      const blocks = []
      const sections = text.split(/\n(?=[一二三四五六七八九十]+[、.．])/)

      for (const section of sections) {
        const lines = section.trim().split('\n').filter(l => l.trim())
        if (lines.length === 0) continue

        let heading = ''
        const bodyLines = []

        for (const line of lines) {
          const trimmed = line.trim()
          if (/^[一二三四五六七八九十]+[、.．]/.test(trimmed) || /^##?\s/.test(trimmed)) {
            heading = trimmed.replace(/^##?\s*/, '')
          } else if (trimmed.startsWith('**') || trimmed.startsWith('#')) {
            heading = trimmed.replace(/^#+\s*/, '').replace(/\*\*/g, '')
          } else {
            const formatted = trimmed
              .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
              .replace(/- (.+)/g, '&bull; $1')
              .replace(/^(\d+)[.、] (.+)/, '<strong>$1.</strong> $2')
            bodyLines.push(formatted)
          }
        }

        blocks.push({ heading: heading || lines[0].trim().substring(0, 60), lines: bodyLines })
      }

      if (blocks.length === 0 && text.trim()) {
        blocks.push({
          heading: '',
          lines: text.trim().split('\n').map(l =>
            l.trim().replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
          )
        })
      }

      return blocks
    })

    onBeforeUnmount(() => {
      closeConnection()
    })

    return {
      prompt, loading, planText, excelPath, errorMsg, steps,
      planContent, quickPrompts,
      executeStream, downloadExcel, planBlocks
    }
  }
}
</script>

<style scoped>
.agent-page {
  min-height: calc(100vh - 108px);
  background: linear-gradient(175deg, #f5f0e8 0%, #ede4d8 40%, #e8ddd0 100%);
}

.agent-hero {
  text-align: center;
  padding: 56px 24px 40px;
  position: relative;
  overflow: hidden;
}

.hero-decoration {
  position: absolute;
  top: -60px;
  right: -40px;
  width: 280px;
  height: 280px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(45,106,79,0.06) 0%, transparent 70%);
  pointer-events: none;
}

.agent-hero h1 {
  font-size: 42px;
  font-weight: 900;
  color: #1b3a2d;
  margin-bottom: 12px;
  letter-spacing: -0.5px;
}

.agent-hero p {
  font-size: 16px;
  color: #5c7a68;
  max-width: 560px;
  margin: 0 auto;
  line-height: 1.6;
}

.agent-main {
  max-width: 860px;
  margin: 0 auto;
  padding: 0 24px 80px;
}

.input-card {
  background: rgba(255,255,255,0.88);
  backdrop-filter: blur(18px);
  border-radius: 24px;
  border: 1.5px solid rgba(45,106,79,0.12);
  box-shadow: 0 8px 40px rgba(27,58,45,0.06);
  overflow: hidden;
}

.input-wrapper {
  padding: 28px;
}

.agent-textarea {
  width: 100%;
  padding: 18px 22px;
  border: 1.8px solid rgba(45,106,79,0.15);
  border-radius: 16px;
  font-size: 16px;
  font-family: inherit;
  resize: vertical;
  outline: none;
  transition: all 0.35s cubic-bezier(0.34,1.56,0.64,1);
  background: rgba(245,240,232,0.4);
  color: #1b3a2d;
  line-height: 1.6;
}

.agent-textarea:focus {
  border-color: #2d6a4f;
  box-shadow: 0 0 0 4px rgba(45,106,79,0.08);
  background: #fff;
}

.agent-textarea:disabled {
  opacity: 0.6;
}

.input-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 16px;
  gap: 16px;
  flex-wrap: wrap;
}

.quick-prompts {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  flex: 1;
}

.quick-tag {
  padding: 6px 14px;
  border-radius: 50px;
  font-size: 12.5px;
  color: #2d6a4f;
  background: rgba(45,106,79,0.06);
  cursor: pointer;
  transition: all 0.25s ease;
  border: 1px solid rgba(45,106,79,0.1);
  white-space: nowrap;
}

.quick-tag:hover {
  background: rgba(45,106,79,0.12);
  border-color: #2d6a4f;
}

.btn-execute {
  padding: 14px 32px;
  background: linear-gradient(135deg, #2d6a4f, #40916c);
  color: #fff;
  border: none;
  border-radius: 50px;
  font-size: 15px;
  font-weight: 700;
  cursor: pointer;
  transition: all 0.35s cubic-bezier(0.34,1.56,0.64,1);
  box-shadow: 0 8px 28px rgba(45,106,79,0.25);
  display: flex;
  align-items: center;
  gap: 8px;
  white-space: nowrap;
}

.btn-execute:hover:not(:disabled) {
  transform: translateY(-3px);
  box-shadow: 0 14px 36px rgba(45,106,79,0.35);
}

.btn-execute:disabled {
  opacity: 0.6;
  cursor: not-allowed;
  transform: none;
}

.btn-icon {
  font-size: 12px;
}

.spinning {
  animation: spin 1.2s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.result-area {
  margin-top: 28px;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.steps-panel {
  background: rgba(255,255,255,0.82);
  backdrop-filter: blur(16px);
  border-radius: 20px;
  border: 1.5px solid rgba(45,106,79,0.1);
  padding: 20px 24px;
  box-shadow: 0 4px 24px rgba(27,58,45,0.04);
}

.steps-header {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  font-weight: 700;
  color: #1b3a2d;
  margin-bottom: 14px;
}

.steps-icon {
  font-size: 16px;
  color: #2d6a4f;
}

.steps-count {
  margin-left: auto;
  font-size: 12px;
  color: #5c7a68;
  font-weight: 500;
}

.steps-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.step-item {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 13.5px;
  color: #5c7a68;
  padding: 4px 0;
}

.step-item.active {
  color: #2d6a4f;
  font-weight: 600;
}

.step-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #c4d4c8;
  flex-shrink: 0;
  transition: all 0.3s ease;
}

.step-dot.done {
  background: #40916c;
}

.steps-loading {
  margin-top: 12px;
  padding: 10px 14px;
  background: rgba(45,106,79,0.04);
  border-radius: 10px;
}

.loading-dots {
  font-size: 13px;
  color: #40916c;
  animation: pulse 1.5s ease-in-out infinite;
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.4; }
}

.plan-panel {
  background: rgba(255,255,255,0.9);
  backdrop-filter: blur(20px);
  border-radius: 24px;
  border: 1.5px solid rgba(45,106,79,0.12);
  box-shadow: 0 12px 48px rgba(27,58,45,0.08);
  overflow: hidden;
}

.plan-header {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 20px 28px;
  background: linear-gradient(135deg, rgba(45,106,79,0.06), rgba(64,145,108,0.04));
  border-bottom: 1px solid rgba(45,106,79,0.1);
}

.plan-icon {
  font-size: 18px;
  color: #2d6a4f;
}

.plan-header span:nth-child(2) {
  font-weight: 700;
  font-size: 15px;
  color: #1b3a2d;
}

.btn-download {
  margin-left: auto;
  padding: 8px 18px;
  background: linear-gradient(135deg, #7f5539, #b08968);
  color: #fff;
  border: none;
  border-radius: 50px;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s ease;
  box-shadow: 0 4px 16px rgba(127,85,57,0.2);
}

.btn-download:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 24px rgba(127,85,57,0.3);
}

.plan-content {
  padding: 28px;
  max-height: 70vh;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.plan-content::-webkit-scrollbar {
  width: 5px;
}

.plan-content::-webkit-scrollbar-thumb {
  background: rgba(45,106,79,0.15);
  border-radius: 3px;
}

.plan-block {
  padding-bottom: 16px;
  border-bottom: 1px solid rgba(45,106,79,0.06);
}

.plan-block:last-child {
  border-bottom: none;
  padding-bottom: 0;
}

.block-heading {
  font-size: 17px;
  font-weight: 700;
  color: #1b3a2d;
  margin-bottom: 10px;
  padding: 4px 0;
}

.block-line {
  font-size: 14.5px;
  color: #3a5a45;
  line-height: 1.8;
  padding: 2px 0;
}

.error-panel {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 16px 22px;
  background: rgba(220,80,60,0.06);
  border: 1px solid rgba(220,80,60,0.15);
  border-radius: 14px;
  color: #c0392b;
  font-size: 14px;
}

.error-icon {
  font-size: 18px;
  flex-shrink: 0;
}

@media (max-width: 768px) {
  .agent-hero h1 { font-size: 30px; }
  .input-actions { flex-direction: column; align-items: stretch; }
  .btn-execute { justify-content: center; }
  .quick-prompts { justify-content: center; }
}
</style>
