import { createRouter, createWebHashHistory } from 'vue-router'
import { isLoggedIn } from '../utils/auth'
import Home from '../views/Home.vue'
import Agent from '../views/Agent.vue'
import Chat from '../views/Chat.vue'
import Rag from '../views/Rag.vue'
import Login from '../views/Login.vue'
import Register from '../views/Register.vue'

const routes = [
  {
    path: '/',
    name: 'Home',
    component: Home,
    meta: { title: '首页 - 旅游规划助手' }
  },
  {
    path: '/agent',
    name: 'Agent',
    component: Agent,
    meta: { title: '智能体任务 - 旅游规划助手', requiresAuth: true }
  },
  {
    path: '/chat',
    name: 'Chat',
    component: Chat,
    meta: { title: 'AI聊天 - 旅游规划助手', requiresAuth: true }
  },
  {
    path: '/rag',
    name: 'Rag',
    component: Rag,
    meta: { title: '知识库问答 - 旅游规划助手', requiresAuth: true }
  },
  {
    path: '/login',
    name: 'Login',
    component: Login,
    meta: { title: '登录 - 旅游规划助手' }
  },
  {
    path: '/register',
    name: 'Register',
    component: Register,
    meta: { title: '注册 - 旅游规划助手' }
  }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  document.title = to.meta.title || '旅游规划助手'

  if (to.meta.requiresAuth && !isLoggedIn()) {
    next({ name: 'Login', query: { redirect: to.fullPath } })
  } else if ((to.name === 'Login' || to.name === 'Register') && isLoggedIn()) {
    next({ name: 'Home' })
  } else {
    next()
  }
})

export default router