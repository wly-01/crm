<template>
  <el-container class="layout-container">
    <!-- 侧边栏 -->
    <el-aside :width="isCollapse ? '64px' : '200px'" class="layout-aside">
      <div class="logo">
        <span class="logo-icon">✚</span>
        <span v-if="!isCollapse" class="logo-text">{{ themeStore.theme.logoText }}</span>
      </div>

      <el-scrollbar class="menu-scroll">
        <el-menu
          :default-active="activeMenu"
          :collapse="isCollapse"
          :collapse-transition="false"
          background-color="var(--crm-sidebar-bg)"
          text-color="var(--crm-sidebar-text)"
          active-text-color="#ffffff"
          unique-opened
          @select="handleSelect"
        >
          <NavigationBranch v-for="item in menus" :key="item.id" :item="item" />
        </el-menu>
      </el-scrollbar>

      <!-- 底部业绩目标卡片 -->
      <div v-if="!isCollapse && canViewGoal" class="aside-goal">
        <div class="goal-head">{{ goal?.title || '本季度业绩目标' }}</div>
        <div class="goal-value">{{ goal?.percent == null ? '—' : goal.percent.toFixed(1)+'%' }}</div>
        <div class="goal-progress">
          <div class="goal-inner" :style="{width:Math.min(100,Math.max(0,goal?.percent || 0))+'%'}"></div>
        </div>
        <div v-if="goal?.basis && !goalError" class="goal-num">{{ goal.basis }}</div>
        <div class="goal-num">{{ goalError || (goal?.percent == null ? '当前范围尚未设置本季度或月度目标' : '¥'+goalMoney(goal.actual)+' / ¥'+goalMoney(goal.target)) }}</div>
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
            placeholder="搜索线索名称、酒店/民宿、联系电话"
            :prefix-icon="Search"
            clearable
            @keyup.enter="handleSearch"
          >
            <template #suffix>
              <span class="search-kbd">Ctrl K</span>
            </template>
          </el-input>

          <el-dropdown v-if="newActions.length" trigger="click" @command="handleCreate"><el-button type="primary"><el-icon><Plus /></el-icon>新建</el-button><template #dropdown><el-dropdown-menu><el-dropdown-item v-for="action in newActions" :key="action.path" :command="action.path">{{action.label}}</el-dropdown-item></el-dropdown-menu></template></el-dropdown>

          <el-badge :value="todoStore.data?.total||0" :hidden="!todoStore.data?.total" :max="99" class="notify-badge" @click="router.push('/todo')">
            <el-button link title="查看待办事项" aria-label="查看待办事项"><el-icon class="notify-icon"><Bell /></el-icon></el-button>
          </el-badge>

          <el-dropdown trigger="click" @command="handleCommand">
            <span class="user-info">
              <el-avatar :size="32" :src="userStore.userInfo?.avatar" class="user-avatar">{{ avatarText }}</el-avatar>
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
import NavigationBranch from '@/components/NavigationBranch.vue'
import { buildNavigation } from '@/utils/navigation'
import { ref, computed, watch, onMounted, onBeforeUnmount } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Expand, Fold, ArrowDown, SwitchButton, Search, Plus, Bell, User
} from '@element-plus/icons-vue'
import { useUserStore } from '@/store/user'
import { useThemeStore } from '@/store/theme'
import {useTodoStore} from '@/store/todos'
import { hasPermission } from '@/utils/permission'
import request from '@/utils/request'
import {createActions,quarterGoal} from '@/utils/workspace-actions'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const themeStore = useThemeStore()
const todoStore=useTodoStore()
let todoTimer, todoDebounce
function refreshTodos(){if(userStore.userInfo?.handoverOnly){todoStore.clear();goal.value=null;return}if(document.hidden)return;clearTimeout(todoDebounce);todoDebounce=setTimeout(()=>{todoStore.refresh();refreshGoal()},250)}
watch(()=>route.fullPath,refreshTodos)

const isCollapse = ref(false)
const searchKeyword = ref('')
const searchInputRef = ref(null)

// 权限树直接取自共享 store，菜单会随权限管理页「刷新」实时更新
const permissionTree = computed(() => themeStore.permissionTree)

const menus = computed(() => {
  const rootRoute=router.options.routes.find(r=>r.path==='/')
  return buildNavigation(permissionTree.value,rootRoute?.children || [],userStore.userInfo)
})

const activeMenu = computed(() => route.path)
const currentTitle = computed(() => {
  function find(items) {
    for(const item of items) {
      if(item.fullPath===route.path) return item.meta.title
      const title=find(item.children || [])
      if(title) return title
    }
  }
  return find(menus.value) || route.meta?.title || ''
})

const avatarText = computed(() => {
  const name = userStore.userInfo?.name || 'U'
  return name.slice(0, 1)
})

const handleSelect = (index) => {
  if (index && index !== route.path) {
    router.push(index)
  }
}

const newActions=computed(()=>createActions(userStore.userInfo))
const goal=ref(null),goalError=ref('')
let goalVersion=0
const canViewGoal=computed(()=>!userStore.userInfo?.handoverOnly && hasPermission(userStore.userInfo,'target'))
const goalMoney=value=>Number(value).toLocaleString('zh-CN',{maximumFractionDigits:2})
async function refreshGoal(){const version=++goalVersion;if(!canViewGoal.value){goal.value=null;return}try{const result=await request.get('/targets',{silent:true});if(version===goalVersion){goal.value=quarterGoal(result.data);goalError.value=''}}catch{if(version===goalVersion){goal.value=null;goalError.value='目标加载失败，请稍后刷新'}}}
const handleCreate = path => {
  if(newActions.value.some(action=>action.path===path)) router.push({path,query:{action:'new'}})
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

onMounted(async () => {
  window.addEventListener('keydown', handleGlobalKeydown)
  try { await userStore.fetchUserInfo() } catch { return }
  if (userStore.userInfo?.handoverOnly) { router.replace('/clue/lead');return }
  refreshTodos()
  todoTimer=setInterval(refreshTodos,60000)
  window.addEventListener('crm:business-changed',refreshTodos)
  document.addEventListener('visibilitychange',refreshTodos)
  themeStore.loadTheme().then(() => themeStore.applyTheme())
  // 加载权限树（含菜单图标/名称/排序元数据），用于菜单展示
  themeStore.refreshPermissionTree(true)
})

onBeforeUnmount(() => {
  goalVersion++
  clearInterval(todoTimer);clearTimeout(todoDebounce);todoStore.clear()
  window.removeEventListener('crm:business-changed',refreshTodos)
  document.removeEventListener('visibilitychange',refreshTodos)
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
  background-color: var(--crm-sidebar-bg);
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
  background: var(--crm-primary);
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
  border-right: 3px solid var(--crm-primary);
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
  background: var(--crm-primary);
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
  background-color: var(--crm-primary);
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
