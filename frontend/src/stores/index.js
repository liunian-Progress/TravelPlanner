import { defineStore } from 'pinia'

export const useAppStore = defineStore('app', {
  state: () => ({
    // 智能体任务相关状态
    agent: {
      prompt: '',
      advanced: {
        prompt: '',
        sessionId: '',
        systemPrompt: '',
        maxSteps: 10
      },
      stream: {
        prompt: ''
      },
      results: {
        sync: '',
        advanced: '',
        stream: ''
      },
      loading: {
        sync: false,
        advanced: false,
        stream: false
      },
      eventSource: null
    },
    // AI聊天相关状态
    chat: {
      message: '',
      chatId: '',
      stream: {
        message: '',
        chatId: ''
      },
      results: {
        sync: '',
        stream: ''
      },
      loading: {
        sync: false,
        stream: false
      },
      eventSource: null
    },
    // 知识库问答相关状态
    rag: {
      message: '',
      chatId: '',
      result: '',
      loading: false,
      eventSource: null
    }
  }),
  actions: {
    // 智能体任务相关操作
    setAgentPrompt(prompt) {
      this.agent.prompt = prompt
    },
    setAdvancedAgent(data) {
      this.agent.advanced = { ...this.agent.advanced, ...data }
    },
    setStreamAgentPrompt(prompt) {
      this.agent.stream.prompt = prompt
    },
    setAgentResult(type, result) {
      this.agent.results[type] = result
    },
    setAgentLoading(type, loading) {
      this.agent.loading[type] = loading
    },
    setAgentEventSource(eventSource) {
      this.agent.eventSource = eventSource
    },
    
    // AI聊天相关操作
    setChatMessage(message) {
      this.chat.message = message
    },
    setChatId(chatId) {
      this.chat.chatId = chatId
    },
    setStreamChatMessage(message) {
      this.chat.stream.message = message
    },
    setStreamChatId(chatId) {
      this.chat.stream.chatId = chatId
    },
    setChatResult(type, result) {
      this.chat.results[type] = result
    },
    setChatLoading(type, loading) {
      this.chat.loading[type] = loading
    },
    setChatEventSource(eventSource) {
      this.chat.eventSource = eventSource
    },
    
    // 知识库问答相关操作
    setRagMessage(message) {
      this.rag.message = message
    },
    setRagChatId(chatId) {
      this.rag.chatId = chatId
    },
    setRagResult(result) {
      this.rag.result = result
    },
    setRagLoading(loading) {
      this.rag.loading = loading
    },
    setRagEventSource(eventSource) {
      this.rag.eventSource = eventSource
    }
  }
})