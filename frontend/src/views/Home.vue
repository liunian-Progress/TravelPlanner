<template>
  <div class="home">
    <section class="hero">
      <div class="hero-bg-overlay"></div>
      <div class="hero-left">
        <span class="hero-badge">AI TRAVEL 人生是旷野</span>
        <h1>
          探索世界<br/>
          <span>从一条想法开始</span>
        </h1>
        <p>
          不再做攻略，让 AI 帮你完成整段旅程设计
        </p>

        <div class="hero-input">
          <router-link to="/chat">
            说点什么，比如：去日本看樱花 &rarr;
          </router-link>
        </div>

        <div class="hero-actions">
          <router-link to="/agent" class="btn-secondary">
            智能体任务 &rarr;
          </router-link>
        </div>

        <div class="hero-stats">
          <div class="stat">
            <b>SSE</b>
            <span>流式</span>
          </div>
          <div class="stat">
            <b>RAG</b>
            <span>增强</span>
          </div>
          <div class="stat">
            <b>7天</b>
            <span>存储</span>
          </div>
        </div>
      </div>

      <div class="hero-right"></div>
    </section>

    <section class="features">
      <div class="section-title">
        <h2>为什么选择我们的 AI 旅行助手</h2>
        <p>三种强大能力，打造属于你的完美旅程</p>
      </div>

      <div class="features-grid">
        <div class="feature-card card-0">
          <div class="icon-wrapper icon-agent">
            <svg viewBox="0 0 48 48" fill="none" class="icon-svg">
              <rect x="8" y="4" width="32" height="40" rx="6" stroke="#2d6a4f" stroke-width="2.5" fill="none"/>
              <circle cx="24" cy="22" r="7" stroke="#2d6a4f" stroke-width="2.5" fill="none"/>
              <circle cx="24" cy="22" r="3" fill="#2d6a4f"/>
              <line x1="24" y1="29" x2="24" y2="36" stroke="#2d6a4f" stroke-width="2.5" stroke-linecap="round"/>
              <line x1="19" y1="36" x2="29" y2="36" stroke="#2d6a4f" stroke-width="2.5" stroke-linecap="round"/>
              <circle cx="20" cy="11" r="3" fill="#2d6a4f" opacity="0.6"/>
              <circle cx="28" cy="11" r="3" fill="#2d6a4f" opacity="0.6"/>
            </svg>
          </div>
          <h3>智能体任务</h3>
          <p>使用 PlannerManus 智能体，自动拆解旅行需求，多步骤执行规划任务，生成详细行程</p>
        </div>
        <div class="feature-card card-1">
          <div class="icon-wrapper icon-chat">
            <svg viewBox="0 0 48 48" fill="none" class="icon-svg">
              <rect x="6" y="8" width="36" height="26" rx="7" stroke="#7f5539" stroke-width="2.5" fill="none"/>
              <polygon points="18,38 22,34 26,34 22,38" fill="#7f5539"/>
              <circle cx="18" cy="21" r="2.5" fill="#7f5539"/>
              <circle cx="24" cy="21" r="2.5" fill="#7f5539"/>
              <circle cx="30" cy="21" r="2.5" fill="#7f5539"/>
            </svg>
          </div>
          <h3>AI 对话聊天</h3>
          <p>实时流式对话，AI 根据你的偏好推荐景点、美食、交通方案，聊天记录云端保存</p>
        </div>
        <div class="feature-card card-2">
          <div class="icon-wrapper icon-knowledge">
            <svg viewBox="0 0 48 48" fill="none" class="icon-svg">
              <rect x="8" y="6" width="22" height="36" rx="3" stroke="#40916c" stroke-width="2.5" fill="none"/>
              <line x1="14" y1="14" x2="24" y2="14" stroke="#40916c" stroke-width="2" stroke-linecap="round"/>
              <line x1="14" y1="20" x2="24" y2="20" stroke="#40916c" stroke-width="2" stroke-linecap="round"/>
              <line x1="14" y1="26" x2="22" y2="26" stroke="#40916c" stroke-width="2" stroke-linecap="round"/>
              <rect x="28" y="10" width="14" height="28" rx="2" stroke="#40916c" stroke-width="2" fill="none" opacity="0.7"/>
              <line x1="32" y1="16" x2="38" y2="16" stroke="#40916c" stroke-width="1.5" stroke-linecap="round" opacity="0.7"/>
              <line x1="32" y1="21" x2="38" y2="21" stroke="#40916c" stroke-width="1.5" stroke-linecap="round" opacity="0.7"/>
              <line x1="32" y1="26" x2="36" y2="26" stroke="#40916c" stroke-width="1.5" stroke-linecap="round" opacity="0.7"/>
            </svg>
          </div>
          <h3>知识库问答</h3>
          <p>RAG 增强检索，基于海量旅行资料精准回答，支持北京、上海等热门城市攻略</p>
        </div>
      </div>
    </section>

    <section class="cta">
      <div class="cta-card">
        <h2>准备好开始你的旅程了吗？</h2>
        <router-link to="/register" class="btn-cta">
          开始体验
        </router-link>
      </div>
    </section>
  </div>
</template>

<script>
export default {
  name: 'Home'
}
</script>

<style scoped>
.home {
  background: linear-gradient(175deg, #f5f0e8 0%, #ede4d8 50%, #e8ddd0 100%);
}

.hero {
  position: relative;
  display: flex;
  min-height: calc(100vh - 60px);
  overflow: hidden;
}

.hero-bg-overlay {
  position: absolute;
  inset: 0;
  background: linear-gradient(
      135deg,
      rgba(45, 106, 79, 0.22) 0%,
      rgba(64, 145, 108, 0.18) 35%,
      rgba(127, 85, 57, 0.2) 65%,
      rgba(45, 106, 79, 0.14) 100%
  );
  z-index: 1;
}

.hero-left {
  width: 46%;
  padding: 130px 80px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  position: relative;
  z-index: 2;
}

.hero-badge {
  font-size: 13.5px;
  letter-spacing: 3.5px;
  color: #2d6a4f;
  background: rgba(255,255,255,0.78);
  padding: 8px 22px;
  border-radius: 50px;
  display: inline-block;
  margin-bottom: 28px;
  box-shadow: 0 6px 20px rgba(45, 106, 79, 0.18);
}

.hero-left h1 {
  font-size: 64px;
  font-weight: 900;
  line-height: 1.12;
  color: #1b3a2d;
  margin-bottom: 20px;
}

.hero-left h1 span {
  background: linear-gradient(90deg, #2d6a4f, #40916c, #7f5539);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
}

.hero-left p {
  font-size: 19px;
  color: #5c7a68;
  line-height: 1.55;
  max-width: 420px;
  margin-bottom: 40px;
}

.hero-input {
  margin-bottom: 45px;
}

.hero-input a {
  display: block;
  padding: 22px 36px;
  border-radius: 50px;
  background: rgba(255, 255, 255, 0.93);
  backdrop-filter: blur(14px);
  text-decoration: none;
  color: #1b3a2d;
  font-size: 18.5px;
  box-shadow: 0 18px 45px rgba(45, 106, 79, 0.2);
  border: 1px solid rgba(45, 106, 79, 0.18);
  transition: all 0.45s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.hero-input a:hover {
  transform: translateY(-8px) scale(1.03);
  box-shadow: 0 28px 60px rgba(45, 106, 79, 0.28);
}

.btn-secondary {
  margin-top: 0;
  color: #2d6a4f;
  font-weight: 600;
  text-decoration: underline;
  font-size: 17px;
}

.btn-secondary:hover {
  color: #40916c;
}

.hero-stats {
  display: flex;
  gap: 52px;
  margin-top: 55px;
}

.stat b {
  font-size: 27px;
  background: linear-gradient(90deg, #40916c, #2d6a4f);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
}

.stat span {
  font-size: 13.5px;
  color: #5c7a68;
  display: block;
  margin-top: 6px;
}

.hero-right {
  width: 54%;
  background: url('https://images.unsplash.com/photo-1501785888041-af3ef285b470') center/cover no-repeat;
  position: relative;
}

.hero-right::after {
  content: '';
  position: absolute;
  inset: 0;
  background: linear-gradient(to right, rgba(245,240,232,0.82) 10%, rgba(245,240,232,0.18) 100%);
}

.features {
  padding: 120px 5% 120px;
  background: linear-gradient(180deg, #ede4d8 0%, #f5f0e8 100%);
}

.section-title {
  text-align: center;
  margin-bottom: 80px;
}

.section-title h2 {
  font-size: 42px;
  font-weight: 800;
  color: #1b3a2d;
  margin-bottom: 16px;
}

.section-title p {
  font-size: 19px;
  color: #5c7a68;
  max-width: 520px;
  margin: 0 auto;
}

.features-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(340px, 1fr));
  gap: 32px;
  max-width: 1280px;
  margin: 0 auto;
}

.feature-card {
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(18px);
  border-radius: 32px;
  padding: 48px 38px;
  box-shadow: 0 20px 50px rgba(27, 58, 45, 0.08),
  0 0 0 1px rgba(255,255,255,0.7) inset;
  transition: all 0.5s cubic-bezier(0.34, 1.56, 0.64, 1);
  border: 2px solid transparent;
  position: relative;
  overflow: hidden;
}

.feature-card:hover {
  transform: translateY(-18px);
  box-shadow: 0 35px 75px rgba(27, 58, 45, 0.14);
}

.feature-card::before {
  content: '';
  position: absolute;
  top: -50%;
  left: -50%;
  width: 60%;
  height: 60%;
  background: radial-gradient(circle, rgba(255,255,255,0.6) 0%, transparent 70%);
  opacity: 0;
  transition: all 0.6s;
  pointer-events: none;
}

.feature-card:hover::before {
  opacity: 1;
  transform: translate(40%, 30%);
}

.card-0 { border-color: rgba(45, 106, 79, 0.18); }
.card-1 { border-color: rgba(127, 85, 57, 0.18); }
.card-2 { border-color: rgba(64, 145, 108, 0.18); }

.icon-wrapper {
  width: 82px;
  height: 82px;
  border-radius: 24px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 32px;
  background: linear-gradient(135deg, #ffffff, #f5f0e8);
  box-shadow: 0 12px 30px rgba(27,58,45,0.08);
  transition: transform 0.4s ease;
}

.icon-svg {
  width: 42px;
  height: 42px;
  display: block;
}

.feature-card:hover .icon-wrapper {
  transform: scale(1.12) rotate(6deg);
}

.feature-card h3 {
  font-size: 26px;
  font-weight: 700;
  color: #1b3a2d;
  margin-bottom: 18px;
}

.feature-card p {
  font-size: 16px;
  line-height: 1.75;
  color: #5c7a68;
}

.cta {
  padding: 110px 40px;
}

.cta-card {
  max-width: 760px;
  margin: 0 auto;
  background: linear-gradient(135deg, #1b3a2d 0%, #2d5a42 100%);
  color: white;
  padding: 88px 70px;
  border-radius: 42px;
  text-align: center;
  box-shadow: 0 35px 90px rgba(27, 58, 45, 0.4);
  position: relative;
}

.cta-card::before {
  content: '';
  position: absolute;
  inset: 0;
  background: linear-gradient(135deg, rgba(64, 145, 108, 0.15), rgba(127, 85, 57, 0.1));
  pointer-events: none;
}

.cta-card h2 {
  font-size: 40px;
  font-weight: 800;
  margin-bottom: 32px;
}

.btn-cta {
  display: inline-block;
  padding: 19px 56px;
  background: linear-gradient(90deg, #40916c, #2d6a4f, #7f5539);
  color: #fff;
  font-size: 19px;
  font-weight: 700;
  border-radius: 50px;
  text-decoration: none;
  box-shadow: 0 15px 40px rgba(64, 145, 108, 0.4);
  transition: all 0.4s ease;
}

.btn-cta:hover {
  transform: translateY(-5px) scale(1.05);
  box-shadow: 0 25px 55px rgba(64, 145, 108, 0.55);
}

@media (max-width: 1024px) {
  .hero { flex-direction: column; min-height: auto; padding-bottom: 80px; }
  .hero-left, .hero-right { width: 100%; }
  .hero-left { padding: 100px 40px; }
}
</style>
