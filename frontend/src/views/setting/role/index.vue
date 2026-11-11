<template>
  <div class="page">
    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="keyword" placeholder="搜索角色名称" :prefix-icon="Search" clearable style="width: 240px" />
        <el-button type="primary" :icon="Plus" @click="openDialog()">新增角色</el-button>
      </div>

      <el-table v-loading="loading" :data="filteredRoles" stripe>
        <el-table-column prop="name" label="角色名称" width="140" />
        <el-table-column prop="code" label="角色编码" width="170" />
        <el-table-column prop="memberCount" label="成员数" width="90" />
        <el-table-column prop="desc" label="描述" min-width="200" />
        <el-table-column prop="status" label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === '启用' ? 'success' : 'info'" size="small">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" link @click="openDialog(row)">编辑</el-button>
            <el-button size="small" type="warning" link @click="openPermission(row)">权限设置</el-button>
            <el-button size="small" type="danger" link @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination class="pager" background layout="total, prev, pager, next" :total="filteredRoles.length" :page-size="10" />
    </el-card>

    <!-- 新增/编辑角色弹窗 -->
    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑角色' : '新增角色'" width="520px">
      <el-form :model="form" label-width="90px">
        <div class="section-title">基础信息</div>
        <el-form-item label="角色名称" required>
          <el-input v-model="form.name" placeholder="请输入" />
        </el-form-item>
        <el-form-item label="角色编码">
          <el-input v-model="form.code" placeholder="留空自动生成" :disabled="isEdit" />
        </el-form-item>
        <el-form-item label="角色状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="form.desc" type="textarea" :rows="3" placeholder="请输入" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">返回</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">提交</el-button>
      </template>
    </el-dialog>

    <!-- 权限设置弹窗 -->
    <el-dialog v-model="permissionVisible" :title="`权限设置 - ${currentRole?.name || ''}`" width="560px" top="5vh">
      <div class="section-title">权限信息</div>
      <el-tree
        ref="permTreeRef"
        :data="permissionTree"
        show-checkbox
        node-key="id"
        :props="{ label: 'name', children: 'children' }"
        default-expand-all
      />
      <template #footer>
        <el-button @click="permissionVisible = false">返回</el-button>
        <el-button type="primary" :loading="submitting" @click="savePermission">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, nextTick, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import {
  listRoles, createRole, updateRole, deleteRole, getPermissionTree
} from '@/api/system'

const keyword = ref('')
const dialogVisible = ref(false)
const permissionVisible = ref(false)
const isEdit = ref(false)
const loading = ref(false)
const submitting = ref(false)

const roles = ref([])
const permissionTree = ref([])
const currentRole = ref(null)
const permTreeRef = ref(null)

const form = reactive({ id: null, name: '', code: '', desc: '', status: 1 })

const filteredRoles = computed(() => {
  return roles.value.filter((r) =>
    !keyword.value || r.name.includes(keyword.value) || r.code.includes(keyword.value)
  )
})

const loadData = async () => {
  loading.value = true
  try {
    const res = await listRoles()
    roles.value = res.data || []
  } finally {
    loading.value = false
  }
}

const loadPermissionTree = async () => {
  const res = await getPermissionTree()
  permissionTree.value = res.data || []
}

const openDialog = (row) => {
  if (row) {
    isEdit.value = true
    Object.assign(form, {
      id: row.id,
      name: row.name,
      code: row.code,
      desc: row.desc || '',
      status: row.status === '停用' ? 0 : 1
    })
  } else {
    isEdit.value = false
    Object.assign(form, { id: null, name: '', code: '', desc: '', status: 1 })
  }
  dialogVisible.value = true
}

const submitForm = async () => {
  if (!form.name) {
    ElMessage.warning('请输入角色名称')
    return
  }
  const payload = {
    name: form.name,
    code: form.code || null,
    desc: form.desc || null,
    status: form.status
  }
  submitting.value = true
  try {
    if (isEdit.value) {
      await updateRole(form.id, payload)
      ElMessage.success('角色已更新')
    } else {
      await createRole(payload)
      ElMessage.success('角色已添加')
    }
    dialogVisible.value = false
    await loadData()
  } finally {
    submitting.value = false
  }
}

const openPermission = (row) => {
  currentRole.value = row
  permissionVisible.value = true
  nextTick(() => {
    permTreeRef.value?.setCheckedKeys(row.permissionIds || [])
  })
}

const savePermission = async () => {
  const keys = permTreeRef.value?.getCheckedKeys() || []
  submitting.value = true
  try {
    // 仅保存叶子节点权限 ID（父节点仅用于展示层级）
    await updateRole(currentRole.value.id, {
      name: currentRole.value.name,
      code: currentRole.value.code,
      desc: currentRole.value.desc || null,
      status: currentRole.value.status === '停用' ? 0 : 1,
      permissionIds: keys
    })
    ElMessage.success('权限已保存')
    permissionVisible.value = false
    await loadData()
  } finally {
    submitting.value = false
  }
}

const handleDelete = async (row) => {
  await ElMessageBox.confirm(`确定删除角色「${row.name}」吗？`, '提示', {
    type: 'warning',
    confirmButtonText: '删除',
    cancelButtonText: '取消'
  })
  await deleteRole(row.id)
  ElMessage.success('已删除')
  await loadData()
}

onMounted(() => {
  loadData()
  loadPermissionTree()
})
</script>

<style scoped>
.toolbar { display: flex; gap: 12px; margin-bottom: 16px; }
.pager { margin-top: 16px; justify-content: flex-end; }
.section-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 16px;
  padding-bottom: 8px;
  border-bottom: 1px solid #f0f2f5;
}
</style>
