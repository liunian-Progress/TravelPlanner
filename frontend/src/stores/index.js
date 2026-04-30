import { defineStore } from 'pinia'
import { getToken, getUser, setToken, setUser, removeToken, removeUser } from '../utils/auth'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: getToken() || '',
    user: getUser() || null
  }),
  getters: {
    isLoggedIn: (state) => !!state.token,
    username: (state) => state.user?.username || '',
    userId: (state) => state.user?.userId || null
  },
  actions: {
    login(token, user) {
      this.token = token
      this.user = user
      setToken(token)
      setUser(user)
    },
    logout() {
      this.token = ''
      this.user = null
      removeToken()
      removeUser()
    }
  }
})
