import { defineStore } from 'pinia'
import { login as loginApi, logout as logoutApi, getUserInfo } from '@/api/auth'
import { getToken, setToken, removeToken, getUser, setUser, removeUser } from '@/utils/auth'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: getToken() || '',
    userInfo: getUser() || null
  }),
  getters: {
    isLoggedIn: (state) => !!state.token
  },
  actions: {
    async login(loginForm) {
      const res = await loginApi(loginForm)
      // 后端约定返回 { code, data: { token, user } }
      const data = res.data || res
      this.token = data.token
      this.userInfo = data.user
      setToken(data.token)
      setUser(data.user)
      return data
    },
    async fetchUserInfo() {
      const res = await getUserInfo()
      this.userInfo = res.data || res
      setUser(this.userInfo)
      return this.userInfo
    },
    async logout() {
      try {
        await logoutApi()
      } catch (e) {
        // 忽略退出接口异常
      }
      this.resetState()
    },
    resetState() {
      this.token = ''
      this.userInfo = null
      removeToken()
      removeUser()
    }
  }
})
