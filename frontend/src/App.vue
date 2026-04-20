<template>
  <div class="app-container">
    <header class="header">
      <div class="container">
        <div class="header-content">
          <div class="logo">
            <el-icon class="logo-icon"><Compass /></el-icon>
            <span>旅游规划助手</span>
          </div>
          <nav class="nav">
            <router-link to="/" class="nav-item">首页</router-link>
            <router-link to="/agent" class="nav-item">智能体任务</router-link>
            <router-link to="/chat" class="nav-item">AI聊天</router-link>
            <router-link to="/rag" class="nav-item">知识库问答</router-link>
          </nav>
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
      <div class="container">
        <p>© 2026 旅游规划助手 · AI 行程规划、聊天与知识问答</p>
      </div>
    </footer>
  </div>
</template>

<script>
import { Compass } from '@element-plus/icons-vue'

export default {
  name: 'App',
  components: {
    Compass
  }
}
</script>

<style scoped>
.app-container {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background: linear-gradient(180deg, #f8fbff 0%, #edf3fb 100%);
}

.header {
  background: rgba(255, 255, 255, 0.82);
  box-shadow: 0 16px 32px rgba(31, 45, 61, 0.08);
  backdrop-filter: blur(16px);
  position: sticky;
  top: 0;
  z-index: 1000;
  border-bottom: 1px solid rgba(255, 255, 255, 0.75);
}

.header-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 0;
}

.logo {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 20px;
  font-weight: 700;
  color: #1f5eff;
}

.logo-icon {
  font-size: 24px;
}

.nav {
  display: flex;
  gap: 10px;
  padding: 6px;
  border-radius: 999px;
  background: rgba(64, 158, 255, 0.08);
}

.nav-item {
  color: #303133;
  text-decoration: none;
  font-size: 15px;
  font-weight: 500;
  transition: all 0.3s ease;
  position: relative;
  padding: 10px 16px;
  border-radius: 999px;
}

.nav-item:hover {
  color: #1f5eff;
  background: rgba(255, 255, 255, 0.72);
}

.nav-item.router-link-active {
  color: #1f5eff;
  background: #ffffff;
  box-shadow: 0 8px 18px rgba(64, 158, 255, 0.16);
}

.main {
  flex: 1;
}

.footer {
  background: rgba(255, 255, 255, 0.72);
  padding: 22px 0;
  border-top: 1px solid rgba(31, 45, 61, 0.08);
}

.footer p {
  margin: 0;
  text-align: center;
  color: #606266;
  font-size: 14px;
}

.container {
  width: 100%;
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 20px;
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.3s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

@media (max-width: 768px) {
  .header-content {
    flex-direction: column;
    gap: 14px;
    padding: 15px 0;
  }
  
  .nav {
    width: 100%;
    overflow-x: auto;
    justify-content: flex-start;
  }
  
  .nav-item {
    font-size: 14px;
    white-space: nowrap;
  }
}
</style>