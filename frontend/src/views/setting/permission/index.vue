<template>
  <div class="page">
    <el-card shadow="never">
      <el-tabs v-model="activeTab">
        <!-- ============ Tab 1：权限管理 ============ -->
        <el-tab-pane label="权限管理" name="menu">
          <!-- 顶部工具栏 -->
          <div class="toolbar">
            <div class="toolbar-left">
              <el-button type="primary" :icon="Plus" @click="handleAdd">新增权限</el-button>
              <el-button :icon="Refresh" @click="loadData">刷新</el-button>
            </div>
            <div class="toolbar-right">
              <el-input
                v-model="keyword"
                placeholder="搜索名称 / 编码"
                :prefix-icon="Search"
                clearable
                style="width: 240px"
              />
            </div>
          </div>

          <!-- 树形权限表格 -->
          <el-table
            v-loading="loading"
            :data="filteredTree"
            row-key="id"
            :tree-props="{ children: 'children' }"
            default-expand-all
            :header-cell-style="headerStyle"
            class="perm-table"
          >
            <el-table-column label="权限名称" min-width="240">
              <template #default="{ row }">
                <span class="perm-name" :class="{ 'perm-name-dir': row.parentId == null }">
                  <el-icon v-if="row.icon || row.type === 2" class="perm-icon"><component :is="row.icon || 'Document'" /></el-icon>
                  {{ row.name }}
                </span>
              </template>
            </el-table-column>
            <el-table-column label="类型" width="90" align="center">
              <template #default="{ row }">
                <span class="type-badge" :class="'type-' + (row.type || 1)">
                  {{ typeLabel(row.type) }}
                </span>
              </template>
            </el-table-column>
            <el-table-column prop="code" label="权限编码" min-width="180">
              <template #default="{ row }">
                <span class="perm-code">{{ row.code }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="sortOrder" label="排序" width="70" align="center" />
            <el-table-column label="状态" width="90" align="center">
              <template #default="{ row }">
                <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small" effect="light" round>
                  {{ row.status === 1 ? '启用' : '停用' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="描述" min-width="180" show-overflow-tooltip>
              <template #default="{ row }">
                <span class="perm-desc">{{ descOf(row) }}</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="200" fixed="right">
              <template #default="{ row }">
                <el-button v-if="row.type !== 3" size="small" class="op-add" link :icon="Plus" @click="handleAddChild(row)">下级</el-button>
                <el-button size="small" class="op-edit" link :icon="EditPen" @click="openMenuEdit(row)">编辑</el-button>
                <el-button size="small" class="op-del" link :icon="Delete" @click="handleDelete(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <!-- ============ Tab 2：主题样式 ============ -->
        <el-tab-pane label="主题样式" name="theme">
          <div class="theme-form">
            <el-form :model="themeForm" label-width="120px" style="max-width: 560px">
              <el-form-item label="系统名称">
                <el-input v-model="themeForm.logoText" placeholder="如：慕安 CRM" />
              </el-form-item>
              <el-form-item label="主题主色">
                <div class="color-picker-row">
                  <el-color-picker v-model="themeForm.primaryColor" />
                  <el-input v-model="themeForm.primaryColor" placeholder="#409eff" style="width:160px" />
                  <span class="color-hint">按钮、链接、高亮等主色</span>
                </div>
              </el-form-item>
              <el-form-item label="侧边栏背景色">
                <div class="color-picker-row">
                  <el-color-picker v-model="themeForm.sidebarBg" />
                  <el-input v-model="themeForm.sidebarBg" placeholder="#0d1b2a" style="width:160px" />
                </div>
              </el-form-item>
              <el-form-item label="侧边栏文字色">
                <div class="color-picker-row">
                  <el-color-picker v-model="themeForm.sidebarText" />
                  <el-input v-model="themeForm.sidebarText" placeholder="#8ba3c0" style="width:160px" />
                </div>
              </el-form-item>
              <el-form-item label="全局字号">
                <el-select v-model="themeForm.fontSize" style="width:160px">
                  <el-option label="小 (12px)" value="12" />
                  <el-option label="标准 (14px)" value="14" />
                  <el-option label="大 (16px)" value="16" />
                </el-select>
              </el-form-item>
              <el-form-item>
                <el-button type="primary" :loading="savingTheme" @click="saveTheme">保存主题</el-button>
                <el-button @click="resetTheme">恢复默认</el-button>
              </el-form-item>
            </el-form>
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <!-- 编辑权限弹窗 -->
    <el-dialog v-model="menuEditVisible" title="编辑权限" width="480px">
      <el-form :model="menuEditForm" label-width="90px">
        <el-form-item label="权限名称">
          <el-input v-model="menuEditForm.name" placeholder="请输入权限名称" />
        </el-form-item>
        <el-form-item label="权限编码">
          <el-input v-model="menuEditForm.code" disabled />
        </el-form-item>
        <el-form-item label="图标">
          <el-input v-model="menuEditForm.icon" placeholder="Element Plus 图标名，如 Goods、User" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="menuEditForm.sortOrder" :min="0" style="width:100%" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="menuEditForm.status" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="menuEditVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingMenu" @click="saveMenu">保存</el-button>
      </template>
    </el-dialog>

    <!-- 新增权限弹窗 -->
    <el-dialog v-model="createVisible" :title="createForm.parentId ? `新增下级权限（${createForm.parentName}）` : '新增权限'" width="480px">
      <el-form :model="createForm" label-width="90px">
        <el-form-item v-if="createForm.parentId" label="上级权限">
          <el-input :model-value="createForm.parentName" disabled />
        </el-form-item>
        <el-form-item label="权限名称">
          <el-input v-model="createForm.name" placeholder="请输入权限名称" />
        </el-form-item>
        <el-form-item label="权限编码">
          <el-input v-model="createForm.code" placeholder="如 product:label、customer:list" />
        </el-form-item>
        <el-form-item label="类型">
          <el-radio-group v-model="createForm.type">
            <el-radio :value="1">目录</el-radio>
            <el-radio :value="2">菜单</el-radio>
            <el-radio :value="3">按钮</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="图标">
          <el-input v-model="createForm.icon" placeholder="Element Plus 图标名，如 Goods、User" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="createForm.sortOrder" :min="0" style="width:100%" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="createForm.status" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingCreate" @click="saveCreate">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Plus, Refresh, EditPen, Delete } from '@element-plus/icons-vue'
import { updateMenu, getThemeConfig, updateThemeConfig, createPermission, deletePermission } from '@/api/system'
import { useThemeStore } from '@/store/theme'

const themeStore = useThemeStore()

const activeTab = ref('menu')
const loading = ref(false)
const keyword = ref('')

// ============ 编辑弹窗状态 ============
const menuEditVisible = ref(false)
const savingMenu = ref(false)
const menuEditForm = ref({ id: null, name: '', code: '', icon: '', sortOrder: 0, status: 1 })

// ============ 新增权限弹窗状态 ============
const createVisible = ref(false)
const savingCreate = ref(false)
const createForm = ref({ parentId: null, parentName: '', name: '', code: '', icon: '', type: 2, sortOrder: 0, status: 1 })

// ============ 主题状态 ============
const savingTheme = ref(false)
const themeForm = ref({
  logoText: '慕安 CRM',
  primaryColor: '#409eff',
  sidebarBg: '#0d1b2a',
  sidebarText: '#8ba3c0',
  fontSize: '14'
})

// ============ 权限树 ============
const permissionTree = computed(() => themeStore.permissionTree)

// 类型映射：1=目录，2=菜单，3=按钮
const typeLabel = (type) => ({ 1: '目录', 2: '菜单', 3: '按钮' }[type] || '目录')

// 权限描述映射（后端无 description 字段，前端按 code 生成语义描述）
const descMap = {
  dashboard: '工作台首页，展示数据概况与快捷入口',
  'dashboard:overview': '查看整体业务数据概况',
  'dashboard:trend': '查看客户趋势图表',
  'dashboard:common': '常用功能快捷入口',
  'dashboard:public': '公共中心',
  'dashboard:funnel': '销售漏斗概览',
  'dashboard:payment': '回款金额趋势分析',
  clue: '销售线索管理模块',
  'clue:lead': '销售线索列表与跟进',
  'clue:pool': '线索池管理与分配',
  customer: '客户管理模块',
  'customer:list': '客户列表与详情',
  'customer:sea': '公海客户领取与分配',
  'customer:contact': '联系人信息维护',
  'customer:follow': '客户跟进记录',
  order: '订单与合同管理模块',
  'order:product': '产品报价与下单',
  'order:contract': '合同签订与管理',
  'order:payment': '回款与开票管理',
  'order:sales': '销售订单、商品明细与价格调整记录',
  'order:pricing': '客户VIP、优惠策略与套餐配置',
  product: '产品管理模块',
  'product:archive': '产品档案维护',
  'product:category': '产品分类管理',
  'product:unit': '产品单位配置',
  'product:price': '产品价格管理',
  approval: '审批管理模块',
  'approval:list': '审批申请与待办',
  'approval:flow': '审批流程配置',
  data: '数据统计分析模块',
  'data:customer': '客户数据分析',
  'data:funnel': '销售漏斗分析',
  'data:follow': '客户跟进分析',
  'data:payment': '销售与回款分析',
  setting: '系统设置模块',
  'setting:employee': '员工账号与信息管理',
  'setting:role': '角色与权限分配',
  'setting:department': '组织架构与部门管理',
  'setting:permission': '菜单与权限配置',
  todo: '个人待办事项',
  target: '业务目标设定'
}
const descOf = (row) => descMap[row.code] || (row.type === 1 ? '目录模块' : '菜单功能')

// 表头样式
const headerStyle = {
  background: '#fafbfc',
  color: '#606266',
  fontWeight: '600'
}

// 搜索过滤（保留命中节点及其完整子树）
const filteredTree = computed(() => {
  const kw = keyword.value.trim().toLowerCase()
  if (!kw) return permissionTree.value
  const filterNode = (nodes) => {
    const result = []
    nodes.forEach((n) => {
      const selfMatch = (n.name || '').toLowerCase().includes(kw) || (n.code || '').toLowerCase().includes(kw)
      const filteredChildren = n.children ? filterNode(n.children) : []
      // 自身命中：保留整棵子树；子节点命中：保留命中子节点
      const children = selfMatch ? n.children : (filteredChildren.length ? filteredChildren : undefined)
      if (selfMatch || filteredChildren.length) {
        result.push({ ...n, children })
      }
    })
    return result
  }
  return filterNode(permissionTree.value)
})

const loadData = async () => {
  loading.value = true
  try {
    await themeStore.refreshPermissionTree(true)
  } finally {
    loading.value = false
  }
}

// ============ 新增权限 ============
const handleAdd = () => {
  createForm.value = { parentId: null, parentName: '', name: '', code: '', icon: '', type: 2, sortOrder: 0, status: 1 }
  createVisible.value = true
}

const handleAddChild = (row) => {
  createForm.value = {
    parentId: row.id,
    parentName: row.name,
    name: '',
    code: row.type === 1 ? '' : row.code + ':',
    icon: '',
    type: 2,
    sortOrder: 0,
    status: 1
  }
  createVisible.value = true
}

const saveCreate = async () => {
  if (!createForm.value.name.trim()) {
    ElMessage.warning('请输入权限名称')
    return
  }
  if (!createForm.value.code.trim()) {
    ElMessage.warning('请输入权限编码')
    return
  }
  savingCreate.value = true
  try {
    await createPermission({
      parentId: createForm.value.parentId,
      name: createForm.value.name.trim(),
      code: createForm.value.code.trim(),
      icon: createForm.value.icon || null,
      type: createForm.value.type,
      sortOrder: createForm.value.sortOrder,
      status: createForm.value.status
    })
    ElMessage.success('权限已创建')
    createVisible.value = false
    await loadData()
  } finally {
    savingCreate.value = false
  }
}

const handleDelete = (row) => {
  ElMessageBox.confirm(`确定删除权限「${row.name}」吗？删除后不可恢复。`, '删除确认', {
    type: 'warning',
    confirmButtonText: '删除',
    cancelButtonText: '取消'
  }).then(async () => {
    try {
      await deletePermission(row.id)
      ElMessage.success('权限已删除')
      await loadData()
    } catch (e) {
      // 错误已由拦截器提示
    }
  }).catch(() => {})
}

// ============ 编辑权限 ============
const openMenuEdit = (row) => {
  menuEditForm.value = {
    id: row.id,
    name: row.name,
    code: row.code,
    icon: row.icon || '',
    sortOrder: row.sortOrder || 0,
    status: row.status != null ? row.status : 1
  }
  menuEditVisible.value = true
}

const saveMenu = async () => {
  savingMenu.value = true
  try {
    await updateMenu(menuEditForm.value.id, {
      name: menuEditForm.value.name,
      icon: menuEditForm.value.icon || null,
      sortOrder: menuEditForm.value.sortOrder,
      status: menuEditForm.value.status
    })
    ElMessage.success('权限已更新')
    menuEditVisible.value = false
    await loadData()
  } finally {
    savingMenu.value = false
  }
}

// ============ 主题方法 ============
const loadTheme = async () => {
  try {
    const res = await getThemeConfig()
    if (res.data) {
      themeForm.value = { ...themeForm.value, ...res.data }
    }
  } catch (e) {}
}

const saveTheme = async () => {
  savingTheme.value = true
  try {
    await updateThemeConfig(themeForm.value)
    themeStore.theme = { ...themeForm.value }
    themeStore.applyTheme()
    ElMessage.success('主题已保存并应用')
  } finally {
    savingTheme.value = false
  }
}

const resetTheme = () => {
  themeForm.value = {
    logoText: '慕安 CRM',
    primaryColor: '#409eff',
    sidebarBg: '#0d1b2a',
    sidebarText: '#8ba3c0',
    fontSize: '14'
  }
}

onMounted(() => {
  loadData()
  loadTheme()
})
</script>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.toolbar-left {
  display: flex;
  gap: 12px;
}

/* 树形表格 */
.perm-table :deep(.el-table__row) {
  transition: background-color 0.15s;
}

.perm-table :deep(.el-table__row:hover > td) {
  background-color: #f0f7ff !important;
}

.perm-name {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
  color: #303133;
}

.perm-name-dir {
  font-weight: 600;
  color: #1f2d3d;
}

.perm-icon {
  color: #a0a9b8;
}

.perm-code {
  font-family: 'JetBrains Mono', 'Menlo', 'Consolas', monospace;
  font-size: 12px;
  color: #606266;
  background: #f5f7fa;
  border-radius: 4px;
  padding: 2px 8px;
  letter-spacing: 0.2px;
}

.perm-desc {
  font-size: 13px;
  color: #909399;
}

/* 类型标签：胶囊（目录灰 / 菜单蓝 / 按钮橙） */
.type-badge {
  display: inline-block;
  padding: 2px 12px;
  border-radius: 20px;
  font-size: 12px;
  line-height: 20px;
  font-weight: 500;
}

.type-1 {
  color: #909399;
  background: #f4f4f5;
}

.type-2 {
  color: #409eff;
  background: #ecf5ff;
}

.type-3 {
  color: #e6a23c;
  background: #fdf6ec;
}

/* 操作列：下级青绿 / 编辑蓝 / 删除红 */
.op-add {
  color: #14b8a6;
}

.op-add:hover {
  color: #0d9488;
}

.op-edit {
  color: #409eff;
}

.op-del {
  color: #f56c6c;
}

.op-del:hover {
  color: #e03535;
}

.theme-form { padding: 8px 0; }

.color-picker-row {
  display: flex;
  align-items: center;
  gap: 12px;
}

.color-hint {
  font-size: 12px;
  color: #909399;
}
</style>
