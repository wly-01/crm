import { defineStore } from 'pinia'
import { getThemeConfig, getPermissionTree } from '@/api/system'

// 主题与菜单元数据 store
export const useThemeStore = defineStore('theme', {
  state: () => ({
    theme: {
      primaryColor: '#409eff',
      sidebarBg: '#0d1b2a',
      sidebarText: '#8ba3c0',
      logoText: '慕安 CRM',
      fontSize: '14'
    },
    loaded: false,
    // 菜单元数据：permissionId -> { name, icon, sortOrder, status }
    menuMeta: {},
    // 全局权限树（含菜单 icon/name/sortOrder/status 元数据），供侧边栏与权限管理页共享
    permissionTree: []
  }),

  getters: {
    // 生成 CSS 变量对象，用于 :root 绑定
    cssVars(state) {
      const t = state.theme
      return {
        '--crm-primary': t.primaryColor,
        '--crm-sidebar-bg': t.sidebarBg,
        '--crm-sidebar-text': t.sidebarText,
        '--crm-font-size': t.fontSize + 'px'
      }
    }
  },

  actions: {
    async loadTheme() {
      if (this.loaded) return this.theme
      try {
        const res = await getThemeConfig()
        if (res.data) {
          this.theme = { ...this.theme, ...res.data }
        }
      } catch (e) {
        // 主题加载失败时使用默认值，不阻塞登录
      }
      this.loaded = true
      return this.theme
    },

    applyTheme() {
      const t = this.theme
      const root = document.documentElement
      root.style.setProperty('--crm-primary', t.primaryColor)
      root.style.setProperty('--crm-sidebar-bg', t.sidebarBg)
      root.style.setProperty('--crm-sidebar-text', t.sidebarText)
      root.style.setProperty('--crm-font-size', t.fontSize + 'px')
    },

    // 拉取并缓存全局权限树，供侧边栏菜单与权限管理页共用
    async refreshPermissionTree(force = false) {
      if (!force && this.permissionTree.length) return this.permissionTree
      try {
        const res = await getPermissionTree()
        this.permissionTree = res.data || []
      } catch (e) {
        // 拉取失败时保留旧数据
      }
      return this.permissionTree
    }
  }
})
