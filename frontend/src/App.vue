<template>
  <div class="app-container">
    <header class="header">
      <div class="header-inner">
        <router-link to="/" class="logo">
          <span class="logo-icon">&#127807;</span>
          <span class="logo-text">旅行规划</span>
        </router-link>
        <nav class="nav">
          <router-link to="/" class="nav-item">首页</router-link>
          <router-link to="/agent" class="nav-item">智能体</router-link>
          <router-link to="/chat" class="nav-item">AI聊天</router-link>
          <router-link to="/rag" class="nav-item">知识库</router-link>
        </nav>
        <div class="header-actions">
          <template v-if="authStore.isLoggedIn">
            <span class="user-badge">
              <span class="user-avatar">{{ authStore.username.charAt(0).toUpperCase() }}</span>
              <span class="user-name">{{ authStore.username }}</span>
            </span>
            <button class="btn-logout" @click="handleLogout">退出</button>
          </template>
          <template v-else>
            <router-link to="/login" class="btn-login">登录</router-link>
            <router-link to="/register" class="btn-register">注册</router-link>
          </template>
        </div>
      </div>
    </header>

    <main class="main">
      <router-view v-slot="{ Component }">
        <transition name="fade" mode="out-in">
          <component :is="Component" />
        </transition>
      </router-view>
    </main>

    <footer class="footer">
      <p>&copy; 2026 旅行规划助手 &middot; 用AI规划你的完美旅程</p>
    </footer>
  </div>
</template>

<script>
import { useRouter } from 'vue-router'
import { useAuthStore } from './stores'
import { apiPost } from './utils/api'

export default {
  name: 'App',
  setup() {
    const router = useRouter()
    const authStore = useAuthStore()

    const handleLogout = async () => {
      try {
        await apiPost('/auth/logout', { token: authStore.token })
      } catch {}
      authStore.logout()
      router.push('/')
    }

    return { authStore, handleLogout }
  }
}
</script>

<style>
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

body {
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', 'PingFang SC', 'Hiragino Sans GB', 'Microsoft YaHei', sans-serif;
  -webkit-font-smoothing: antialiased;
  background: linear-gradient(175deg, #f5f0e8 0%, #ede4d8 50%, #e8ddd0 100%);
  color: #1b3a2d;
}

a {
  color: #2d6a4f;
  text-decoration: none;
}
</style>

<style scoped>
.app-container {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background: linear-gradient(175deg, #f5f0e8 0%, #ede4d8 50%, #e8ddd0 100%);
}

.header {
  background: rgba(255, 255, 255, 0.82);
  backdrop-filter: blur(20px);
  position: sticky;
  top: 0;
  z-index: 1000;
  border-bottom: 1px solid rgba(45, 106, 79, 0.12);
  box-shadow: 0 2px 20px rgba(27, 58, 45, 0.05);
}

.header-inner {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 24px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  height: 60px;
}

.logo {
  display: flex;
  align-items: center;
  gap: 8px;
  text-decoration: none;
}

.logo-icon {
  font-size: 24px;
}

.logo-text {
  font-size: 19px;
  font-weight: 800;
  color: #1b3a2d;
  letter-spacing: -0.3px;
}

.nav {
  display: flex;
  gap: 4px;
  padding: 4px;
  border-radius: 999px;
  background: rgba(45, 106, 79, 0.05);
}

.nav-item {
  padding: 7px 18px;
  border-radius: 999px;
  font-size: 14px;
  font-weight: 500;
  color: #5c7a68;
  text-decoration: none;
  transition: all 0.35s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.nav-item:hover {
  color: #2d6a4f;
  background: rgba(45, 106, 79, 0.08);
}

.nav-item.router-link-active {
  color: #ffffff;
  background: linear-gradient(135deg, #2d6a4f, #40916c);
  box-shadow: 0 4px 16px rgba(45, 106, 79, 0.3);
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.user-badge {
  display: flex;
  align-items: center;
  gap: 8px;
}

.user-avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: linear-gradient(135deg, #2d6a4f, #40916c);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  font-weight: 700;
}

.user-name {
  font-size: 14px;
  font-weight: 500;
  color: #1b3a2d;
}

.btn-logout {
  padding: 6px 14px;
  border: 1.5px solid rgba(45, 106, 79, 0.2);
  border-radius: 8px;
  background: #fff;
  color: #2d6a4f;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.35s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.btn-logout:hover {
  background: rgba(45, 106, 79, 0.06);
}

.btn-login {
  padding: 7px 18px;
  border: 1.5px solid #2d6a4f;
  border-radius: 8px;
  color: #2d6a4f;
  font-size: 14px;
  font-weight: 600;
  text-decoration: none;
  transition: all 0.35s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.btn-login:hover {
  background: rgba(45, 106, 79, 0.06);
}

.btn-register {
  padding: 7px 18px;
  background: linear-gradient(135deg, #2d6a4f, #40916c);
  border-radius: 8px;
  color: #fff;
  font-size: 14px;
  font-weight: 600;
  text-decoration: none;
  transition: all 0.35s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.btn-register:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(45, 106, 79, 0.35);
}

.main {
  flex: 1;
}

.footer {
  padding: 24px 0;
  text-align: center;
  border-top: 1px solid rgba(45, 106, 79, 0.08);
  background: rgba(27, 58, 45, 0.02);
}

.footer p {
  color: #5c7a68;
  font-size: 13px;
  margin: 0;
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.25s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

@media (max-width: 768px) {
  .header-inner {
    flex-wrap: wrap;
    height: auto;
    padding: 10px 16px;
    gap: 10px;
  }
  .nav {
    order: 3;
    width: 100%;
    overflow-x: auto;
  }
  .nav-item {
    font-size: 13px;
    white-space: nowrap;
  }
}
</style>
