<template>
  <div class="page">
    <div class="perm-layout">
      <!-- 左侧权限树 -->
      <el-card shadow="never" class="perm-tree-card">
        <template #header>
          <div class="card-title">权限列表</div>
        </template>
        <el-tree
          ref="treeRef"
          v-loading="loading"
          :data="permissionTree"
          node-key="id"
          :props="{ label: 'name', children: 'children' }"
          default-expand-all
          highlight-current
          :current-node-key="selectedModuleId"
          @node-click="handleNodeClick"
        >
          <template #default="{ data }">
            <span>{{ data.name }}</span>
          </template>
        </el-tree>
      </el-card>

      <!-- 右侧角色-权限矩阵 -->
      <el-card shadow="never" class="perm-matrix-card">
        <template #header>
          <div class="matrix-head">
            <div class="card-title">
              权限矩阵
              <span v-if="selectedModule" class="module-tag">{{ selectedModule.name }}</span>
            </div>
            <div v-if="selectedModule" class="matrix-actions">
              <template v-if="!editing">
                <el-button type="primary" @click="startEdit">修改</el-button>
              </template>
              <template v-else>
                <el-button @click="cancelEdit">取消</el-button>
                <el-button type="primary" :loading="saving" @click="save">保存</el-button>
              </template>
            </div>
          </div>
        </template>

        <!-- 未选择模块 -->
        <el-empty
          v-if="!selectedModule"
          description="点击左侧权限列表中的模块，查看并配置各角色权限"
        />

        <!-- 已选择模块 -->
        <template v-else>
          <el-table :data="matrixRows" border>
            <el-table-column prop="name" label="功能权限" width="180" fixed />
            <el-table-column
              v-for="role in roles"
              :key="role.id"
              :label="role.name"
              align="center"
              min-width="110"
            >
              <template #default="{ row }">
                <el-checkbox
                  v-if="editing"
                  :model-value="row[role.id]"
                  @change="(val) => (row[role.id] = val)"
                />
                <el-icon v-else-if="row[role.id]" color="#67c23a"><CircleCheckFilled /></el-icon>
                <el-icon v-else color="#c0c4cc"><CircleClose /></el-icon>
              </template>
            </el-table-column>
          </el-table>

          <div class="matrix-toolbar">
            <el-checkbox
              v-if="editing"
              :model-value="isAllChecked"
              :indeterminate="isIndeterminate"
              @change="toggleAll"
            >全选本模块</el-checkbox>
            <el-alert
              title="提示：勾选后点击「保存」即可为各角色批量配置该模块下的权限；系统管理员可在此设置。"
              type="info" :closable="false" show-icon
            />
          </div>
        </template>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { CircleCheckFilled, CircleClose } from '@element-plus/icons-vue'
import { listRoles, getPermissionTree, updateRolePermissions } from '@/api/system'

const roles = ref([])
const permissionTree = ref([])
const loading = ref(false)
const saving = ref(false)
const editing = ref(false)

const selectedModuleId = ref(null)
const treeRef = ref(null)

// 当前选中的模块（一级节点）
const selectedModule = computed(() => {
  if (selectedModuleId.value == null) return null
  return permissionTree.value.find((n) => n.id === selectedModuleId.value) || null
})

// 当前模块下的叶子权限行（无子权限的模块，用模块本身一行）
const moduleRows = computed(() => {
  const m = selectedModule.value
  if (!m) return []
  const children = m.children && m.children.length ? m.children : [m]
  return children.map((c) => ({ id: c.id, name: c.name }))
})

// 构造矩阵：每个叶子权限一行，标记各角色是否拥有
const matrixRows = computed(() => {
  return moduleRows.value.map((row) => {
    const out = { id: row.id, name: row.name }
    roles.value.forEach((role) => {
      const ids = role.permissionIds || []
      out[role.id] = ids.includes(row.id)
    })
    return out
  })
})

const loadData = async () => {
  loading.value = true
  try {
    const [roleRes, permRes] = await Promise.all([listRoles(), getPermissionTree()])
    roles.value = roleRes.data || []
    permissionTree.value = permRes.data || []
    // 默认选中第一个模块
    if (!selectedModuleId.value && permissionTree.value.length) {
      selectedModuleId.value = permissionTree.value[0].id
    }
  } finally {
    loading.value = false
  }
}

const handleNodeClick = (data) => {
  // 只对一级模块做联动；点击子权限也归到其父模块
  if (data.children && data.children.length) {
    selectedModuleId.value = data.id
  } else if (data.parentId) {
    selectedModuleId.value = data.parentId
    treeRef.value?.setCurrentKey(data.parentId)
  } else {
    selectedModuleId.value = data.id
  }
  editing.value = false
}

// 全选判断
const isAllChecked = computed(() => {
  const rows = matrixRows.value
  if (!rows.length) return false
  return roles.value.every((role) =>
    rows.every((row) => row[role.id])
  )
})

const isIndeterminate = computed(() => {
  const rows = matrixRows.value
  if (!rows.length) return false
  let anyChecked = false
  let anyUnchecked = false
  rows.forEach((row) => {
    roles.value.forEach((role) => {
      row[role.id] ? (anyChecked = true) : (anyUnchecked = true)
    })
  })
  return anyChecked && anyUnchecked
})

const toggleAll = (val) => {
  matrixRows.value.forEach((row) => {
    roles.value.forEach((role) => {
      row[role.id] = val
    })
  })
}

const startEdit = () => {
  editing.value = true
}

const cancelEdit = () => {
  editing.value = false
  loadData()
}

const save = async () => {
  const m = selectedModule.value
  if (!m) return
  saving.value = true
  try {
    // 逐个角色提交其完整权限 ID 集合
    for (const role of roles.value) {
      const roleIds = new Set(role.permissionIds || [])

      // 移除本模块下所有叶子权限，再按当前勾选加回
      moduleRows.value.forEach((row) => roleIds.delete(row.id))
      matrixRows.value.forEach((row) => {
        if (row[role.id]) roleIds.add(row.id)
      })

      await updateRolePermissions(role.id, Array.from(roleIds))
    }
    ElMessage.success('权限已保存')
    editing.value = false
    await loadData()
  } finally {
    saving.value = false
  }
}

onMounted(loadData)
</script>

<style scoped>
.perm-layout {
  display: grid;
  grid-template-columns: 300px 1fr;
  gap: 16px;
}

.card-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}

.matrix-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.module-tag {
  margin-left: 8px;
  font-size: 12px;
  font-weight: 400;
  color: #409eff;
  background: #ecf5ff;
  border-radius: 4px;
  padding: 2px 8px;
}

.matrix-actions {
  display: flex;
  gap: 8px;
}

.matrix-toolbar {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-top: 16px;
}

.matrix-toolbar .el-alert {
  flex: 1;
}

@media (max-width: 1100px) {
  .perm-layout { grid-template-columns: 1fr; }
}
</style>
