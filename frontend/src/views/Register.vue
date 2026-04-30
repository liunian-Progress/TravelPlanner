<template>
  <div class="auth-page">
    <div class="auth-decoration top-right"></div>
    <div class="auth-decoration bottom-left"></div>
    <div class="auth-card">
      <div class="auth-header">
        <div class="auth-logo">
          <span class="logo-icon">&#127807;</span>
        </div>
        <h2>注册</h2>
        <p>创建账号开始探索旅行</p>
      </div>
      <form @submit.prevent="handleRegister" class="auth-form">
        <div class="form-group">
          <label>用户名</label>
          <input
            v-model="form.username"
            type="text"
            placeholder="2-20个字符"
            autocomplete="username"
          />
        </div>
        <div class="form-group">
          <label>密码</label>
          <input
            v-model="form.password"
            type="password"
            placeholder="4-50个字符"
            autocomplete="new-password"
          />
        </div>
        <div class="form-group">
          <label>确认密码</label>
          <input
            v-model="form.confirmPassword"
            type="password"
            placeholder="再次输入密码"
            autocomplete="new-password"
          />
        </div>
        <div v-if="errorMsg" class="error-msg">{{ errorMsg }}</div>
        <button type="submit" class="btn-primary" :disabled="loading">
          {{ loading ? '注册中...' : '注 册' }}
        </button>
      </form>
      <div class="auth-footer">
        已有账号？<router-link to="/login">立即登录</router-link>
      </div>
    </div>
  </div>
</template>

<script>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { apiPost } from '../utils/api'
import { useAuthStore } from '../stores'

export default {
  name: 'Register',
  setup() {
    const router = useRouter()
    const authStore = useAuthStore()
    const form = reactive({ username: '', password: '', confirmPassword: '' })
    const loading = ref(false)
    const errorMsg = ref('')

    const handleRegister = async () => {
      errorMsg.value = ''
      if (!form.username || !form.password) {
        errorMsg.value = '请填写用户名和密码'
        return
      }
      if (form.password !== form.confirmPassword) {
        errorMsg.value = '两次输入的密码不一致'
        return
      }
      loading.value = true
      try {
        const res = await apiPost('/auth/register', {
          username: form.username,
          password: form.password
        })
        if (res.code === 0 && res.data) {
          authStore.login(res.data.token, {
            username: res.data.username,
            userId: res.data.userId
          })
          router.push('/')
        } else {
          errorMsg.value = res.message || '注册失败'
        }
      } catch (e) {
        errorMsg.value = e.message || '网络错误'
      } finally {
        loading.value = false
      }
    }

    return { form, loading, errorMsg, handleRegister }
  }
}
</script>

<style scoped>
.auth-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background:
    radial-gradient(ellipse at 15% 50%, rgba(45, 106, 79, 0.08), transparent 55%),
    radial-gradient(ellipse at 80% 20%, rgba(127, 85, 57, 0.06), transparent 50%),
    linear-gradient(175deg, #f5f0e8 0%, #ede4d8 50%, #e8ddd0 100%);
  padding: 20px;
  position: relative;
  overflow: hidden;
}

.auth-decoration {
  position: absolute;
  border-radius: 50%;
  pointer-events: none;
}

.top-right {
  top: -80px;
  right: -60px;
  width: 300px;
  height: 300px;
  background: radial-gradient(circle, rgba(45,106,79,0.05) 0%, transparent 70%);
}

.bottom-left {
  bottom: -100px;
  left: -80px;
  width: 380px;
  height: 380px;
  background: radial-gradient(circle, rgba(127,85,57,0.04) 0%, transparent 70%);
}

.auth-card {
  width: 100%;
  max-width: 400px;
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(20px);
  border-radius: 28px;
  padding: 48px 40px;
  box-shadow:
    0 20px 50px rgba(27, 58, 45, 0.1),
    0 0 0 1px rgba(255, 255, 255, 0.7) inset;
  border: 1.5px solid rgba(45, 106, 79, 0.12);
  position: relative;
  z-index: 1;
}

.auth-header {
  text-align: center;
  margin-bottom: 36px;
}

.auth-logo {
  width: 64px;
  height: 64px;
  margin: 0 auto 16px;
  background: linear-gradient(135deg, #2d6a4f, #40916c);
  border-radius: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 12px 30px rgba(45, 106, 79, 0.25);
}

.logo-icon {
  font-size: 30px;
}

.auth-header h2 {
  font-size: 26px;
  color: #1b3a2d;
  margin: 0 0 8px;
  font-weight: 800;
}

.auth-header p {
  color: #5c7a68;
  font-size: 14px;
  margin: 0;
}

.auth-form {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.form-group label {
  font-size: 13px;
  font-weight: 600;
  color: #1b3a2d;
}

.form-group input {
  padding: 12px 16px;
  border: 1.5px solid rgba(45, 106, 79, 0.15);
  border-radius: 14px;
  font-size: 15px;
  transition: all 0.35s cubic-bezier(0.34, 1.56, 0.64, 1);
  outline: none;
  background: rgba(245, 240, 232, 0.4);
  color: #1b3a2d;
}

.form-group input:focus {
  border-color: #2d6a4f;
  box-shadow: 0 0 0 3px rgba(45, 106, 79, 0.1);
  background: #fff;
}

.error-msg {
  color: #c0392b;
  font-size: 13px;
  text-align: center;
  padding: 8px 12px;
  background: rgba(192, 57, 43, 0.06);
  border-radius: 10px;
}

.btn-primary {
  padding: 14px;
  background: linear-gradient(135deg, #2d6a4f, #40916c);
  color: #fff;
  border: none;
  border-radius: 50px;
  font-size: 16px;
  font-weight: 700;
  cursor: pointer;
  transition: all 0.35s cubic-bezier(0.34, 1.56, 0.64, 1);
  letter-spacing: 2px;
  box-shadow: 0 8px 24px rgba(45, 106, 79, 0.25);
}

.btn-primary:hover:not(:disabled) {
  transform: translateY(-3px);
  box-shadow: 0 14px 32px rgba(45, 106, 79, 0.38);
}

.btn-primary:disabled {
  opacity: 0.65;
  cursor: not-allowed;
}

.auth-footer {
  text-align: center;
  margin-top: 28px;
  color: #5c7a68;
  font-size: 14px;
}

.auth-footer a {
  color: #2d6a4f;
  font-weight: 700;
}

.auth-footer a:hover {
  text-decoration: underline;
}
</style>
