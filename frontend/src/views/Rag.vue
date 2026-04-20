<template>
  <div class="rag">
    <div class="container">
      <div class="page-header">
        <h1>知识库问答</h1>
        <p>基于RAG模型的知识库问答系统，为您提供准确的旅游信息</p>
      </div>
      
      <!-- 流式知识库问答 -->
      <el-card class="card glass-card animate__animated animate__fadeIn">
        <template #header>
          <div class="card-header">
            <el-icon><Document /></el-icon>
            <span>流式知识库问答</span>
          </div>
        </template>
        <el-form :model="ragForm" label-width="80px" class="rag-form">
          <el-form-item label="问题">
            <el-input
              v-model="ragForm.message"
              type="textarea"
              rows="4"
              placeholder="请输入您的问题，例如：北京有哪些景点"
              :class="{ 'is-focused': ragForm.message }"
            ></el-input>
          </el-form-item>
          <el-form-item label="会话ID">
            <el-input 
              v-model="ragForm.chatId" 
              placeholder="请输入会话ID"
              :class="{ 'is-focused': ragForm.chatId }"
            ></el-input>
          </el-form-item>
          <el-form-item>
            <div class="button-row">
            <el-button 
              type="primary" 
              @click="sendRagMessage" 
              :loading="loading.rag"
              class="submit-button"
            >
              发送问题
            </el-button>
            <el-button 
              @click="stopRagStream" 
              v-if="ragEventSource"
              class="stop-button"
            >
              停止流式连接
            </el-button>
            </div>
          </el-form-item>
        </el-form>
        <div v-if="loading.rag" class="stream-tip">
          正在从知识库生成答案，请稍候...
        </div>
        <div v-if="ragResult" class="rag-container">
          <div class="rag-question">
            <div class="question-header">
              <el-icon><QuestionFilled /></el-icon>
              <h3>您的问题：</h3>
            </div>
            <div class="question-content">
              <p>{{ ragForm.message }}</p>
            </div>
          </div>
          <div class="rag-answer">
            <div class="answer-header">
              <el-icon><Check /></el-icon>
              <h3>回答：</h3>
            </div>
            <div class="answer-content">
              <p class="result-text">{{ ragResult }}</p>
            </div>
          </div>
        </div>
      </el-card>
      
      <!-- 常见问题 -->
      <el-card class="card glass-card animate__animated animate__fadeIn" style="margin-top: 30px;">
        <template #header>
          <div class="card-header">
            <el-icon><Reading /></el-icon>
            <span>常见问题</span>
          </div>
        </template>
        <div class="faq-list">
          <div 
            v-for="(faq, index) in faqs" 
            :key="index"
            class="faq-item"
            @click="selectFaq(faq.question)"
          >
            <el-icon><ArrowRight /></el-icon>
            <span>{{ faq.question }}</span>
          </div>
        </div>
      </el-card>
    </div>
  </div>
</template>

<script>
import { ref, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import { Document, QuestionFilled, Check, Reading, ArrowRight } from '@element-plus/icons-vue'
import { buildSseUrl, createSessionId } from '../utils/api'

export default {
  name: 'Rag',
  components: {
    Document,
    QuestionFilled,
    Check,
    Reading,
    ArrowRight
  },
  setup() {
    // 表单数据
    const ragForm = reactive({
      message: '',
      chatId: ''
    })
    
    // 加载状态
    const loading = reactive({
      rag: false
    })
    
    // 结果存储
    const ragResult = ref('')
    
    // 事件源对象
    const ragEventSource = ref(null)
    
    // 常见问题
    const faqs = [
      { question: '北京有哪些著名景点？' },
      { question: '上海的美食推荐有哪些？' },
      { question: '广州的交通如何？' },
      { question: '成都的旅游最佳时间是什么时候？' },
      { question: '杭州有哪些值得去的地方？' }
    ]
    
    // 发送知识库问答消息
    const sendRagMessage = () => {
      if (!ragForm.message) {
        ElMessage.warning('请输入问题')
        return
      }
      
      // 如果没有会话ID，生成一个默认的
      const chatId = ragForm.chatId || createSessionId('rag')
      ragForm.chatId = chatId
      
      loading.rag = true
      ragResult.value = ''
      
      // 关闭之前的连接
      if (ragEventSource.value) {
        ragEventSource.value.close()
      }
      
      // 创建新的EventSource连接
      ragEventSource.value = new EventSource(
        buildSseUrl('/api/rag/chat', {
          message: ragForm.message,
          chatId
        })
      )
      
      ragEventSource.value.onmessage = function(event) {
        ragResult.value += event.data
      }
      
      ragEventSource.value.onerror = function(error) {
        console.error('流式请求错误:', error)
        ragEventSource.value.close()
        ragEventSource.value = null
        loading.rag = false
      }
      
      ragEventSource.value.onopen = function() {
        loading.rag = false
      }
    }
    
    // 停止知识库问答流式连接
    const stopRagStream = () => {
      if (ragEventSource.value) {
        ragEventSource.value.close()
        ragEventSource.value = null
        ElMessage.success('流式连接已关闭')
      }
    }
    
    // 选择常见问题
    const selectFaq = (question) => {
      ragForm.message = question
    }
    
    return {
      ragForm,
      loading,
      ragResult,
      ragEventSource,
      faqs,
      sendRagMessage,
      stopRagStream,
      selectFaq
    }
  }
}
</script>

<style scoped>
.rag {
  padding: 48px 0 72px;
  min-height: 100vh;
  background:
    radial-gradient(circle at top, rgba(103, 194, 58, 0.12), transparent 36%),
    linear-gradient(180deg, #f7fbff 0%, #eef3fb 100%);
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

.rag-form :deep(.el-textarea__inner),
.rag-form :deep(.el-input__wrapper) {
  border-radius: 16px;
  box-shadow: none;
}

.stream-tip {
  margin-top: 8px;
  padding: 12px 16px;
  border-radius: 14px;
  background: rgba(103, 194, 58, 0.1);
  color: #2d7d4d;
  font-size: 14px;
}

.rag-container {
  margin-top: 30px;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.rag-question,
.rag-answer {
  padding: 20px;
  border-radius: 8px;
}

.rag-question {
  background-color: #f5f7fa;
  border-left: 4px solid #409EFF;
}

.rag-answer {
  background-color: #f0f9eb;
  border-left: 4px solid #67C23A;
}

.question-header,
.answer-header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 15px;
}

.question-header h3,
.answer-header h3 {
  margin: 0;
  font-size: 16px;
  color: #303133;
}

.question-content p,
.answer-content p {
  margin: 0;
  line-height: 1.6;
  color: #303133;
  font-family: 'Microsoft YaHei', Arial, sans-serif;
}

.result-text {
  white-space: pre-wrap;
  word-break: break-word;
}

/* 常见问题 */
.faq-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.faq-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 15px;
  background-color: #f5f7fa;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.3s ease;
}

.faq-item:hover {
  background-color: #ecf5ff;
  transform: translateX(5px);
}

.faq-item span {
  color: #303133;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .rag {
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
}
</style>