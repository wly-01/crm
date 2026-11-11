<template>
  <el-container class="layout-container">
    <!-- 侧边栏 -->
    <el-aside :width="isCollapse ? '64px' : '200px'" class="layout-aside">
      <div class="logo">
        <span class="logo-icon">✚</span>
        <span v-if="!isCollapse" class="logo-text">慕安 CRM</span>
      </div>

      <el-scrollbar class="menu-scroll">
        <el-menu
          :default-active="activeMenu"
          :collapse="isCollapse"
          :collapse-transition="false"
          background-color="#0d1b2a"
          text-color="#8ba3c0"
          active-text-color="#ffffff"
          unique-opened
          @select="handleSelect"
        >
          <template v-for="item in menus" :key="item.path">
            <!-- 无子菜单 -->
            <el-menu-item v-if="!item.children" :index="item.fullPath">
              <el-icon><component :is="item.meta.icon" /></el-icon>
              <template #title>{{ item.meta.title }}</template>
            </el-menu-item>

            <!-- 有子菜单 -->
            <el-sub-menu v-else :index="item.fullPath">
              <template #title>
                <el-icon><component :is="item.meta.icon" /></el-icon>
                <span>{{ item.meta.title }}</span>
              </template>
              <el-menu-item
                v-for="child in item.children"
                :key="child.path"
                :index="child.fullPath"
              >
                <el-icon><component :is="child.meta.icon || 'Document'" /></el-icon>
                <template #title>{{ child.meta.title }}</template>
              </el-menu-item>
            </el-sub-menu>
          </template>
        </el-menu>
      </el-scrollbar>

      <!-- 底部业绩目标卡片 -->
      <div v-if="!isCollapse" class="aside-goal">
        <div class="goal-head">Q4 业绩目标</div>
        <div class="goal-value">68%</div>
        <div class="goal-progress">
          <div class="goal-inner" style="width: 68%"></div>
        </div>
        <div class="goal-num">¥71.3万 / ¥104.0万</div>
      </div>
    </el-aside>

    <el-container>
      <!-- 顶部栏 -->
      <el-header class="layout-header">
        <div class="header-left">
          <el-icon class="collapse-btn" @click="isCollapse = !isCollapse">
            <Expand v-if="isCollapse" />
            <Fold v-else />
          </el-icon>
          <el-breadcrumb separator="/">
            <el-breadcrumb-item :to="{ path: '/' }">概览</el-breadcrumb-item>
            <el-breadcrumb-item v-if="currentTitle">{{ currentTitle }}</el-breadcrumb-item>
          </el-breadcrumb>
        </div>

        <div class="header-right">
          <el-input
            ref="searchInputRef"
            v-model="searchKeyword"
            class="header-search"
            placeholder="搜索客户、线索、合同…"
            :prefix-icon="Search"
            clearable
            @keyup.enter="handleSearch"
          >
            <template #suffix>
              <span class="search-kbd">Ctrl K</span>
            </template>
          </el-input>

          <el-button type="primary" @click="handleCreate">
            <el-icon><Plus /></el-icon>新建
          </el-button>

          <el-badge :value="3" class="notify-badge">
            <el-icon class="notify-icon"><Bell /></el-icon>
          </el-badge>

          <el-dropdown trigger="click" @command="handleCommand">
            <span class="user-info">
              <el-avatar :size="32" class="user-avatar">{{ avatarText }}</el-avatar>
              <span class="user-name">{{ userStore.userInfo?.name || '未登录' }}</span>
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item disabled>
                  员工编号：{{ userStore.userInfo?.employeeNo || '-' }}
                </el-dropdown-item>
                <el-dropdown-item disabled>
                  部门：{{ userStore.userInfo?.department || '-' }}
                </el-dropdown-item>
                <el-dropdown-item divided command="profile">
                  <el-icon><User /></el-icon>个人信息
                </el-dropdown-item>
                <el-dropdown-item command="logout">
                  <el-icon><SwitchButton /></el-icon>退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <!-- 主内容区 -->
      <el-main class="layout-main">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Expand, Fold, ArrowDown, SwitchButton, Search, Plus, Bell, User
} from '@element-plus/icons-vue'
import { useUserStore } from '@/store/user'
import { hasPermission } from '@/utils/permission'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const isCollapse = ref(false)
const searchKeyword = ref('')
const searchInputRef = ref(null)

// 从路由表生成菜单（取根布局下的子路由），并计算完整路径
const menus = computed(() => {
  const rootRoute = router.options.routes.find((r) => r.path === '/')
  const userInfo = userStore.userInfo

  const children = (rootRoute?.children || []).filter((item) => {
    if (item.meta?.hidden) return false
    // 根据用户权限过滤菜单
    const perm = item.meta?.permission
    if (!perm) return true
    return hasPermission(userInfo, perm)
  })

  return children.map((item) => {
    const fullPath = `/${item.path}`.replace(/\/+/g, '/')
    const mapped = { ...item, fullPath }
    if (item.children) {
      mapped.children = item.children.map((child) => ({
        ...child,
        fullPath: `${fullPath}/${child.path}`.replace(/\/+/g, '/')
      }))
    }
    return mapped
  })
})

const activeMenu = computed(() => route.path)
const currentTitle = computed(() => route.meta?.title || '')

const avatarText = computed(() => {
  const name = userStore.userInfo?.name || 'U'
  return name.slice(0, 1)
})

const handleSelect = (index) => {
  if (index && index !== route.path) {
    router.push(index)
  }
}

const handleCreate = () => {
  ElMessage.info('新建功能开发中')
}

// 全局搜索：回车后根据关键词跳转到对应业务列表页
const handleSearch = () => {
  const kw = searchKeyword.value.trim()
  if (!kw) return
  // 跳转到线索列表页，并把关键词作为 query 传过去
  router.push({ path: '/clue/lead', query: { keyword: kw } })
}

// Ctrl + K 聚焦搜索框
const handleGlobalKeydown = (e) => {
  if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') {
    e.preventDefault()
    searchInputRef.value?.focus()
  }
}

onMounted(() => {
  window.addEventListener('keydown', handleGlobalKeydown)
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', handleGlobalKeydown)
})

const handleCommand = (command) => {
  if (command === 'profile') {
    router.push('/profile')
  } else if (command === 'logout') {
    ElMessageBox.confirm('确定要退出登录吗？', '提示', {
      confirmButtonText: '退出登录',
      cancelButtonText: '取消',
      type: 'warning'
    })
      .then(async () => {
        await userStore.logout()
        ElMessage.success('已退出登录')
        router.push('/login')
      })
      .catch(() => {})
  }
}
</script>

<style scoped>
.layout-container {
  height: 100%;
}

.layout-aside {
  background-color: #0d1b2a;
  transition: width 0.3s;
  overflow-x: hidden;
  display: flex;
  flex-direction: column;
}

.logo {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: #fff;
  white-space: nowrap;
  overflow: hidden;
  border-bottom: 1px solid rgba(255, 255, 255, 0.06);
}

.logo-icon {
  width: 26px;
  height: 26px;
  background: #409eff;
  border-radius: 6px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  flex-shrink: 0;
}

.logo-text {
  font-weight: 700;
  font-size: 17px;
}

.menu-scroll {
  flex: 1;
}

.layout-aside :deep(.el-menu) {
  border-right: none;
}

.layout-aside :deep(.el-menu-item.is-active) {
  background-color: #1d3a5f;
  border-right: 3px solid #409eff;
}

.layout-aside :deep(.el-sub-menu .el-menu-item.is-active) {
  background-color: #1d3a5f;
}

.aside-goal {
  margin: 12px;
  padding: 14px;
  background: rgba(255, 255, 255, 0.05);
  border-radius: 10px;
  color: #fff;
}

.goal-head {
  font-size: 12px;
  color: #8ba3c0;
}

.goal-value {
  font-size: 22px;
  font-weight: 700;
  margin-top: 4px;
}

.goal-progress {
  height: 6px;
  background: rgba(255, 255, 255, 0.15);
  border-radius: 3px;
  margin-top: 8px;
  overflow: hidden;
}

.goal-inner {
  height: 100%;
  background: #409eff;
  border-radius: 3px;
}

.goal-num {
  font-size: 11px;
  color: #8ba3c0;
  margin-top: 8px;
}

.layout-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 60px;
  background-color: #fff;
  border-bottom: 1px solid #e4e7ed;
  padding: 0 20px;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 16px;
}

.collapse-btn {
  font-size: 20px;
  cursor: pointer;
  color: #606266;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 16px;
}

.header-search {
  width: 260px;
}

.search-kbd {
  font-size: 11px;
  color: #c0c4cc;
  border: 1px solid #e4e7ed;
  border-radius: 3px;
  padding: 1px 5px;
}

.notify-badge {
  cursor: pointer;
}

.notify-icon {
  font-size: 20px;
  color: #606266;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  color: #303133;
  outline: none;
}

.user-avatar {
  background-color: #409eff;
}

.layout-main {
  background-color: #f0f2f5;
  padding: 16px;
  overflow-y: auto;
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>
