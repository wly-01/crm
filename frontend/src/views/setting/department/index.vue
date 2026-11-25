<template>
  <div class="page">
    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="keyword" placeholder="搜索部门名称" :prefix-icon="Search" clearable style="width: 240px" @keyup.enter="loadData" />
        <el-button type="primary" :icon="Plus" @click="openDialog()">新增部门</el-button>
      </div>

      <el-table
        v-loading="loading"
        :data="departments"
        row-key="id"
        default-expand-all
        :tree-props="{ children: 'children' }"
      >
        <el-table-column prop="name" label="部门名称" min-width="220" />
        <el-table-column prop="manager" label="负责人" width="140">
          <template #default="{ row }">
            <el-link v-if="row.manager" type="primary" @click="showManager(row)">{{ row.manager }}</el-link>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="memberCount" label="成员数" width="100" />
        <el-table-column prop="createTime" label="创建时间" width="160"  :formatter="dateTimeCell"/>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" link @click="openDialog(row)">添加子部门</el-button>
            <el-button size="small" link @click="openEdit(row)">编辑</el-button>
            <el-button size="small" type="danger" link @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑部门' : '新增部门'" width="480px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="部门名称" required>
          <el-input v-model="form.name" placeholder="请输入部门名称" />
        </el-form-item>
        <el-form-item label="上级部门">
          <el-tree-select
            v-model="form.parentId"
            :data="parentOptions"
            :props="{ label: 'name', children: 'children', value: 'id' }"
            node-key="id"
            check-strictly
            placeholder="请选择上级部门"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="负责人">
          <el-select v-model="form.managerId" filterable clearable placeholder="选择负责员工">
            <el-option v-for="e in employees" :key="e.id" :label="`${e.name}（${e.employeeNo}）`" :value="e.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">返回</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">提交</el-button>
      </template>
    </el-dialog>
    <el-dialog v-model="managerVisible" title="负责人基本信息" width="460px">
      <el-descriptions v-if="managerInfo" :column="1" border>
        <el-descriptions-item label="姓名">{{ managerInfo.name }}</el-descriptions-item>
        <el-descriptions-item label="员工编码">{{ managerInfo.employeeNo }}</el-descriptions-item>
        <el-descriptions-item label="职务">{{ managerInfo.position || '未填写' }}</el-descriptions-item>
        <el-descriptions-item label="手机号">{{ managerInfo.phone || '未填写' }}</el-descriptions-item>
        <el-descriptions-item label="邮箱">{{ managerInfo.email || '未填写' }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup>
import {dateTimeCell} from '@/utils/date-time'
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import request from '@/utils/request'
const employees=ref([])
const managerVisible=ref(false)
const managerInfo=ref(null)
async function showManager(row) {
  if (!row.managerId) return ElMessage.info('该负责人尚未关联员工，请编辑部门后选择负责人')
  const res=await request.get(`/departments/${row.id}/manager`)
  managerInfo.value=res.data
  managerVisible.value=true
}
import {
  listDepartments, createDepartment, updateDepartment, deleteDepartment
} from '@/api/system'

const keyword = ref('')
const dialogVisible = ref(false)
const isEdit = ref(false)
const loading = ref(false)
const submitting = ref(false)
const departments = ref([])

const form = reactive({ id: null, name: '', parentId: null, manager: '', managerId:null })

// 上级部门选择：加一个"无"顶级选项
const parentOptions = computed(() => [
  { id: 0, name: '无（顶级部门）', children: [] },
  ...departments.value
])

const loadData = async () => {
  loading.value = true
  try {
    const res = await listDepartments(keyword.value)
    departments.value = res.data || []
  } finally {
    loading.value = false
  }
}

const openDialog = (row) => {
  isEdit.value = false
  form.id = null
  form.name = ''
  form.manager = ''
  form.managerId=null
  form.parentId = row ? row.id : 0
  dialogVisible.value = true
}

const openEdit = (row) => {
  isEdit.value = true
  form.id = row.id
  form.name = row.name
  form.manager = row.manager || ''
  form.managerId=row.managerId ?? null
  form.parentId = row.parentId ?? 0
  dialogVisible.value = true
}

const submitForm = async () => {
  if (!form.name) {
    ElMessage.warning('请输入部门名称')
    return
  }
  const payload = {
    parentId: form.parentId && form.parentId !== 0 ? form.parentId : null,
    name: form.name,
    manager: form.managerId ? employees.value.find(e=>e.id===form.managerId)?.name : null,
    managerId: form.managerId ?? null
  }
  submitting.value = true
  try {
    if (isEdit.value) {
      await updateDepartment(form.id, payload)
      ElMessage.success('部门已更新')
    } else {
      await createDepartment(payload)
      ElMessage.success('部门已添加')
    }
    dialogVisible.value = false
    await loadData()
  } finally {
    submitting.value = false
  }
}

const handleDelete = async (row) => {
  await ElMessageBox.confirm(`确定删除部门「${row.name}」吗？`, '提示', {
    type: 'warning',
    confirmButtonText: '删除',
    cancelButtonText: '取消'
  })
  await deleteDepartment(row.id)
  ElMessage.success('已删除')
  await loadData()
}

onMounted(async () => {
  await loadData()
  const res=await request.get('/employees')
  employees.value=res.data
})
</script>

<style scoped>
.toolbar { display: flex; gap: 12px; margin-bottom: 16px; }
</style>
