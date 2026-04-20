<template>
  <div class="agent">
    <div class="container">
      <div class="page-header">
        <h1>智能体任务执行</h1>
        <p>使用PlannerManus智能体处理您的旅游规划请求，支持多种执行模式</p>
      </div>
      
      <!-- 同步模式 -->
      <el-card class="card glass-card animate__animated animate__fadeIn">
        <template #header>
          <div class="card-header">
            <el-icon><Check /></el-icon>
            <span>同步模式</span>
          </div>
        </template>
        <el-form :model="agentForm" label-width="80px" class="agent-form">
          <el-form-item label="请求内容">
            <el-input
              v-model="agentForm.prompt"
              type="textarea"
              rows="4"
              placeholder="请输入您的请求，例如：帮我规划一次北京三日游"
              :class="{ 'is-focused': agentForm.prompt }"
            ></el-input>
          </el-form-item>
          <el-form-item>
            <el-button 
              type="primary" 
              @click="executeAgentSync" 
              :loading="loading.agentSync"
              class="submit-button"
            >
              执行任务
            </el-button>
          </el-form-item>
        </el-form>
        <div v-if="loading.agentSync" class="stream-tip">
          智能体正在处理您的请求，请稍候...
        </div>
        <div v-if="agentSyncResult" class="result">
          <div class="result-header">
            <el-icon><Document /></el-icon>
            <h3>执行结果：</h3>
          </div>
          <div class="result-content result-text">{{ agentSyncResult }}</div>
        </div>
      </el-card>
      
      <!-- 高级同步模式 -->
      <el-card class="card glass-card animate__animated animate__fadeIn" style="margin-top: 30px;">
        <template #header>
          <div class="card-header">
            <el-icon><Setting /></el-icon>
            <span>高级同步模式</span>
          </div>
        </template>
        <el-form :model="advancedAgentForm" label-width="100px" class="agent-form">
          <el-form-item label="请求内容">
            <el-input
              v-model="advancedAgentForm.prompt"
              type="textarea"
              rows="4"
              placeholder="请输入您的请求"
              :class="{ 'is-focused': advancedAgentForm.prompt }"
            ></el-input>
          </el-form-item>
          <el-form-item label="会话ID">
            <el-input 
              v-model="advancedAgentForm.sessionId" 
              placeholder="请输入会话ID"
              :class="{ 'is-focused': advancedAgentForm.sessionId }"
            ></el-input>
          </el-form-item>
          <el-form-item label="系统提示">
            <el-input
              v-model="advancedAgentForm.systemPrompt"
              type="textarea"
              rows="3"
              placeholder="请输入系统提示，例如：你是一个专业的旅游规划师"
              :class="{ 'is-focused': advancedAgentForm.systemPrompt }"
            ></el-input>
          </el-form-item>
          <el-form-item label="最大步骤">
            <el-input-number 
              v-model="advancedAgentForm.maxSteps" 
              :min="1" 
              :max="100"
              class="max-steps-input"
            ></el-input-number>
          </el-form-item>
          <el-form-item>
            <el-button 
              type="primary" 
              @click="executeAgentAdvanced" 
              :loading="loading.agentAdvanced"
              class="submit-button"
            >
              执行高级任务
            </el-button>
          </el-form-item>
        </el-form>
        <div v-if="loading.agentAdvanced" class="stream-tip">
          智能体正在处理您的请求，请稍候...
        </div>
        <div v-if="agentAdvancedResult" class="result">
          <div class="result-header">
            <el-icon><Document /></el-icon>
            <h3>执行结果：</h3>
          </div>
          <div class="result-content result-text">{{ agentAdvancedResult }}</div>
        </div>
      </el-card>
      
      <!-- 流式模式 -->
      <el-card class="card glass-card animate__animated animate__fadeIn" style="margin-top: 30px;">
        <template #header>
          <div class="card-header">
            <el-icon><RefreshLeft /></el-icon>
            <span>流式模式</span>
          </div>
        </template>
        <el-form :model="streamAgentForm" label-width="80px" class="agent-form">
          <el-form-item label="请求内容">
            <el-input
              v-model="streamAgentForm.prompt"
              type="textarea"
              rows="4"
              placeholder="请输入您的请求"
              :class="{ 'is-focused': streamAgentForm.prompt }"
            ></el-input>
          </el-form-item>
          <el-form-item>
            <div class="button-row">
            <el-button 
              type="primary" 
              @click="executeAgentStream" 
              :loading="loading.agentStream"
              class="submit-button"
            >
              执行流式任务
            </el-button>
            <el-button 
              @click="stopAgentStream" 
              v-if="eventSource"
              class="stop-button"
            >
              停止流式连接
            </el-button>
            </div>
          </el-form-item>
        </el-form>
        <div v-if="loading.agentStream" class="stream-tip">
          智能体正在流式生成任务结果，内容将实时显示，请稍候...
        </div>
        <div v-if="agentStreamResult" class="result">
          <div class="result-header">
            <el-icon><Document /></el-icon>
            <h3>执行结果：</h3>
          </div>
          <div class="result-content result-text">{{ agentStreamResult }}</div>
        </div>
      </el-card>
    </div>
  </div>
</template>

<script>
import { ref, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import axios from 'axios'
import { Check, Setting, RefreshLeft, Document } from '@element-plus/icons-vue'
import { buildSseUrl, normalizeApiResponse } from '../utils/api'

export default {
  name: 'Agent',
  components: {
    Check,
    Setting,
    RefreshLeft,
    Document
  },
  setup() {
    // 表单数据
    const agentForm = reactive({
      prompt: ''
    })
    
    const advancedAgentForm = reactive({
      prompt: '',
      sessionId: '',
      systemPrompt: '',
      maxSteps: 10
    })
    
    const streamAgentForm = reactive({
      prompt: ''
    })
    
    // 加载状态
    const loading = reactive({
      agentSync: false,
      agentAdvanced: false,
      agentStream: false
    })
    
    // 结果存储
    const agentSyncResult = ref('')
    const agentAdvancedResult = ref('')
    const agentStreamResult = ref('')
    
    // 事件源对象
    const eventSource = ref(null)
    
    // 执行智能体任务（同步模式）
    const executeAgentSync = async () => {
      if (!agentForm.prompt) {
        ElMessage.warning('请输入请求内容')
        return
      }
      
      loading.agentSync = true
      try {
        const response = await axios.post('/api/agent/execute', null, {
          params: {
            prompt: agentForm.prompt
          }
        })
        
        const normalized = normalizeApiResponse(response.data)

        if (normalized.success) {
          agentSyncResult.value = normalized.content
          ElMessage.success(normalized.message || '任务执行成功')
        } else {
          ElMessage.error(`任务执行失败: ${normalized.message}`)
        }
      } catch (error) {
        ElMessage.error(`请求失败: ${error.message}`)
      } finally {
        loading.agentSync = false
      }
    }
    
    // 执行智能体任务（高级同步模式）
    const executeAgentAdvanced = async () => {
      if (!advancedAgentForm.prompt) {
        ElMessage.warning('请输入请求内容')
        return
      }
      
      loading.agentAdvanced = true
      try {
        const response = await axios.post('/api/agent/execute/advanced', advancedAgentForm)
        
        const normalized = normalizeApiResponse(response.data)

        if (normalized.success) {
          agentAdvancedResult.value = normalized.content
          ElMessage.success(normalized.message || '高级任务执行成功')
        } else {
          ElMessage.error(`高级任务执行失败: ${normalized.message}`)
        }
      } catch (error) {
        ElMessage.error(`请求失败: ${error.message}`)
      } finally {
        loading.agentAdvanced = false
      }
    }
    
    // 执行智能体任务（流式模式）
    const executeAgentStream = () => {
      if (!streamAgentForm.prompt) {
        ElMessage.warning('请输入请求内容')
        return
      }
      
      loading.agentStream = true
      agentStreamResult.value = ''
      
      // 关闭之前的连接
      if (eventSource.value) {
        eventSource.value.close()
      }
      
      // 创建新的EventSource连接
      eventSource.value = new EventSource(
        buildSseUrl('/api/agent/stream', {
          prompt: streamAgentForm.prompt
        })
      )
      
      eventSource.value.onmessage = function(event) {
        agentStreamResult.value += event.data
      }
      
      eventSource.value.onerror = function(error) {
        console.error('流式请求错误:', error)
        eventSource.value.close()
        eventSource.value = null
        loading.agentStream = false
      }
      
      eventSource.value.onopen = function() {
        loading.agentStream = false
      }
    }
    
    // 停止智能体流式连接
    const stopAgentStream = () => {
      if (eventSource.value) {
        eventSource.value.close()
        eventSource.value = null
        ElMessage.success('流式连接已关闭')
      }
    }
    
    return {
      agentForm,
      advancedAgentForm,
      streamAgentForm,
      loading,
      agentSyncResult,
      agentAdvancedResult,
      agentStreamResult,
      eventSource,
      executeAgentSync,
      executeAgentAdvanced,
      executeAgentStream,
      stopAgentStream
    }
  }
}
</script>

<style scoped>
.agent {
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

.max-steps-input {
  width: 100px;
}

.result {
  margin-top: 30px;
  padding: 20px;
  background: linear-gradient(180deg, #f8fbff 0%, #eef5ff 100%);
  border-radius: 18px;
  border: 1px solid rgba(64, 158, 255, 0.12);
  border-left: 4px solid #409EFF;
}

.result-header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 15px;
}

.result-header h3 {
  margin: 0;
  font-size: 16px;
  color: #303133;
}

.result-content {
  white-space: pre-wrap;
  line-height: 1.6;
  color: #303133;
  font-family: 'Microsoft YaHei', Arial, sans-serif;
}

.result-text {
  word-break: break-word;
}

.button-row {
  display: flex;
  width: 100%;
  gap: 12px;
}

.button-row .el-button {
  flex: 1;
}

.agent-form :deep(.el-textarea__inner),
.agent-form :deep(.el-input__wrapper),
.agent-form :deep(.el-input-number) {
  border-radius: 16px;
}

.stream-tip {
  margin-top: 8px;
  padding: 12px 16px;
  border-radius: 14px;
  background: rgba(64, 158, 255, 0.08);
  color: #2b5aac;
  font-size: 14px;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .agent {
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