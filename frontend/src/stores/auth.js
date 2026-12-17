import { defineStore } from 'pinia'
import { login as apiLogin, fetchMe } from '../api/auth'

function readUser() {
  try {
    return JSON.parse(localStorage.getItem('cq_user') || 'null')
  } catch {
    return null
  }
}

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('cq_token') || '',
    user: readUser(),
    initialized: false
  }),
  getters: {
    isAuthenticated: (state) => Boolean(state.token),
    role: (state) => state.user?.role || '',
    isAdmin: (state) => state.user?.role === 'ADMIN',
    canManage: (state) => ['INSTRUCTOR', 'ADMIN'].includes(state.user?.role)
  },
  actions: {
    persist() {
      if (this.token) {
        localStorage.setItem('cq_token', this.token)
      } else {
        localStorage.removeItem('cq_token')
      }
      if (this.user) {
        localStorage.setItem('cq_user', JSON.stringify(this.user))
      } else {
        localStorage.removeItem('cq_user')
      }
    },
    async login(username, password) {
      const result = await apiLogin(username, password)
      this.token = result.token
      this.user = result.user
      this.initialized = true
      this.persist()
      return result
    },
    async restore() {
      if (!this.token) {
        this.initialized = true
        return
      }
      try {
        this.user = await fetchMe()
        this.persist()
      } catch {
        this.logout()
      } finally {
        this.initialized = true
      }
    },
    logout() {
      this.token = ''
      this.user = null
      this.persist()
    }
  }
})
