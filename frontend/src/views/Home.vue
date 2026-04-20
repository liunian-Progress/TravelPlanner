<template>
  <div class="home">
    <!-- 英雄区域 -->
    <section class="hero">
      <div class="container">
        <div class="hero-content animate__animated animate__fadeIn">
          <h1>旅游规划助手</h1>
          <p>智能规划您的完美旅程，让旅行更简单、更有趣</p>
          <div class="hero-buttons">
            <el-button type="primary" size="large" @click="navigateTo('/agent')">
              开始规划
            </el-button>
            <el-button size="large" @click="navigateTo('/chat')">
              智能聊天
            </el-button>
          </div>
        </div>
      </div>
    </section>
    
    <!-- 功能介绍 -->
    <section class="features">
      <div class="container">
        <h2>核心功能</h2>
        <div class="features-grid">
          <div class="feature-card animate__animated animate__fadeInUp">
            <div class="feature-icon">
              <el-icon class="icon"><ChatDotRound /></el-icon>
            </div>
            <h3>智能体任务</h3>
            <p>使用PlnnerManus智能体处理您的旅游规划请求，支持同步和流式模式，为您提供详细的旅行计划。</p>
            <el-button type="primary" @click="navigateTo('/agent')">了解更多</el-button>
          </div>
          
          <div class="feature-card animate__animated animate__fadeInUp" style="animation-delay: 0.2s;">
            <div class="feature-icon">
              <el-icon class="icon"><Message /></el-icon>
            </div>
            <h3>AI聊天</h3>
            <p>与AI助手进行实时对话，获取旅游建议、景点信息和旅行 tips，支持流式响应，体验更流畅。</p>
            <el-button type="primary" @click="navigateTo('/chat')">了解更多</el-button>
          </div>
          
          <div class="feature-card animate__animated animate__fadeInUp" style="animation-delay: 0.4s;">
            <div class="feature-icon">
              <el-icon class="icon"><Document /></el-icon>
            </div>
            <h3>知识库问答</h3>
            <p>基于RAG模型的知识库问答系统，为您提供准确的旅游信息，支持流式响应，获取信息更高效。</p>
            <el-button type="primary" @click="navigateTo('/rag')">了解更多</el-button>
          </div>
        </div>
      </div>
    </section>
    
    <!-- 优势介绍 -->
    <section class="advantages">
      <div class="container">
        <h2>我们的优势</h2>
        <div class="advantages-grid">
          <div class="advantage-item">
            <el-icon class="advantage-icon"><Lightning /></el-icon>
            <h3>智能高效</h3>
            <p>利用先进的AI技术，快速生成个性化的旅游规划方案</p>
          </div>
          
          <div class="advantage-item">
            <el-icon class="advantage-icon"><Star /></el-icon>
            <h3>专业可靠</h3>
            <p>基于丰富的旅游知识库，提供专业、准确的旅游信息</p>
          </div>
          
          <div class="advantage-item">
            <el-icon class="advantage-icon"><RefreshLeft /></el-icon>
            <h3>实时响应</h3>
            <p>支持流式响应，让您实时看到AI的思考过程和结果</p>
          </div>
          
          <div class="advantage-item">
            <el-icon class="advantage-icon"><UserFilled /></el-icon>
            <h3>个性化服务</h3>
            <p>根据您的需求和偏好，提供定制化的旅游建议</p>
          </div>
        </div>
      </div>
    </section>
    
    <!-- 底部 -->
    <footer class="footer">
      <div class="container">
        <p>© 2026 旅游规划助手. 保留所有权利.</p>
      </div>
    </footer>
  </div>
</template>

<script>
import { useRouter } from 'vue-router'
import { ChatDotRound, Message, Document, Lightning, Star, RefreshLeft, UserFilled } from '@element-plus/icons-vue'

export default {
  name: 'Home',
  components: {
    ChatDotRound,
    Message,
    Document,
    Lightning,
    Star,
    RefreshLeft,
    UserFilled
  },
  setup() {
    const router = useRouter()
    
    const navigateTo = (path) => {
      router.push(path)
    }
    
    return {
      navigateTo
    }
  }
}
</script>

<style scoped>
.home {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

/* 英雄区域 */
.hero {
  background: linear-gradient(135deg, #409EFF 0%, #667EEA 100%);
  color: white;
  padding: 120px 0;
  text-align: center;
}

.hero-content h1 {
  font-size: 48px;
  font-weight: 700;
  margin-bottom: 20px;
}

.hero-content p {
  font-size: 20px;
  margin-bottom: 40px;
  opacity: 0.9;
}

.hero-buttons {
  display: flex;
  justify-content: center;
  gap: 20px;
}

/* 功能介绍 */
.features {
  padding: 100px 0;
  background-color: #f8f9fa;
}

.features h2 {
  text-align: center;
  font-size: 36px;
  margin-bottom: 60px;
  color: #303133;
}

.features-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));
  gap: 30px;
}

.feature-card {
  background: white;
  border-radius: 12px;
  padding: 40px;
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.05);
  transition: all 0.3s ease;
  text-align: center;
}

.feature-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 15px 35px rgba(0, 0, 0, 0.1);
}

.feature-icon {
  width: 80px;
  height: 80px;
  background: linear-gradient(135deg, #409EFF 0%, #667EEA 100%);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 0 auto 20px;
}

.feature-icon .icon {
  font-size: 32px;
  color: white;
}

.feature-card h3 {
  font-size: 20px;
  margin-bottom: 15px;
  color: #303133;
}

.feature-card p {
  color: #606266;
  margin-bottom: 20px;
  line-height: 1.6;
}

/* 优势介绍 */
.advantages {
  padding: 100px 0;
  background-color: white;
}

.advantages h2 {
  text-align: center;
  font-size: 36px;
  margin-bottom: 60px;
  color: #303133;
}

.advantages-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(250px, 1fr));
  gap: 30px;
}

.advantage-item {
  text-align: center;
  padding: 30px;
}

.advantage-icon {
  font-size: 48px;
  color: #409EFF;
  margin-bottom: 20px;
}

.advantage-item h3 {
  font-size: 18px;
  margin-bottom: 10px;
  color: #303133;
}

.advantage-item p {
  color: #606266;
  line-height: 1.6;
}

/* 底部 */
.footer {
  background-color: #303133;
  color: white;
  padding: 30px 0;
  text-align: center;
  margin-top: auto;
}

.footer p {
  margin: 0;
  opacity: 0.8;
}

/* 容器 */
.container {
  width: 100%;
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 20px;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .hero-content h1 {
    font-size: 36px;
  }
  
  .hero-content p {
    font-size: 18px;
  }
  
  .hero-buttons {
    flex-direction: column;
    align-items: center;
  }
  
  .features h2,
  .advantages h2 {
    font-size: 28px;
  }
  
  .feature-card {
    padding: 30px;
  }
}
</style>