import { createRouter, createWebHashHistory } from 'vue-router'
import Home from '../views/Home.vue'
import Agent from '../views/Agent.vue'
import Chat from '../views/Chat.vue'
import Rag from '../views/Rag.vue'

const routes = [
  {
    path: '/',
    name: 'Home',
    component: Home,
    meta: {
      title: '首页 - 旅游规划助手'
    }
  },
  {
    path: '/agent',
    name: 'Agent',
    component: Agent,
    meta: {
      title: '智能体任务 - 旅游规划助手'
    }
  },
  {
    path: '/chat',
    name: 'Chat',
    component: Chat,
    meta: {
      title: 'AI聊天 - 旅游规划助手'
    }
  },
  {
    path: '/rag',
    name: 'Rag',
    component: Rag,
    meta: {
      title: '知识库问答 - 旅游规划助手'
    }
  }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

// 全局前置守卫，设置页面标题
router.beforeEach((to, from, next) => {
  document.title = to.meta.title || '旅游规划助手'
  next()
})

export default router