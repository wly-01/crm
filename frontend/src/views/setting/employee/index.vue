<template>
  <div class="page">
    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="keyword" placeholder="搜索员工姓名 / 编号" :prefix-icon="Search" clearable style="width: 240px" />
        <el-select v-model="deptFilter" placeholder="所属部门" clearable style="width: 160px">
          <el-option v-for="d in departmentOptions" :key="d.id" :label="d.name" :value="d.name" />
        </el-select>
        <el-button type="primary" :icon="Plus" @click="openDialog()">新增员工</el-button>
      </div>

      <el-table v-loading="loading" :data="filteredEmployees" stripe>
        <el-table-column prop="employeeNo" label="员工编码" width="130" />
        <el-table-column prop="name" label="员工姓名" width="110" />
        <el-table-column prop="department" label="所属部门" width="130">
          <template #default="{ row }">
            <el-tag size="small" type="info">{{ row.department || '-' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="角色" min-width="200">
          <template #default="{ row }">
            <el-tag
              v-for="r in row.roles"
              :key="r.id"
              size="small"
              class="role-tag"
            >{{ r.name }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="position" label="职务" width="110" />
        <el-table-column prop="phone" label="手机号" width="130" />
        <el-table-column prop="status" label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === '在职' ? 'success' : 'info'" size="small">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" link @click="openDialog(row)">编辑</el-button>
            <el-button size="small" type="danger" link @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination class="pager" background layout="total, prev, pager, next" :total="filteredEmployees.length" :page-size="10" />
    </el-card>

    <!-- 新增/编辑员工弹窗 -->
    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑员工' : '新增员工'" width="640px" top="5vh">
      <el-form :model="form" label-width="90px" class="employee-form">
        <div class="section-title">基础信息</div>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="员工姓名" required>
              <el-input v-model="form.name" placeholder="请输入" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="员工编码">
              <el-input v-model="form.employeeNo" placeholder="留空自动生成（如 E1006）" :disabled="isEdit" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="手机号码" required>
              <el-input v-model="form.phone" placeholder="登录账号，请正确填写" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="isEdit ? '重置密码' : '密码'" :required="!isEdit">
              <el-input v-model="form.password" type="password" :placeholder="isEdit ? '留空表示不修改' : '请输入（6-20位）'" show-password />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="邮箱">
              <el-input v-model="form.email" placeholder="请输入" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="微信">
              <el-input v-model="form.wechat" placeholder="请输入" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="出生日期">
              <el-date-picker v-model="form.birth" type="date" placeholder="请选择" style="width: 100%" value-format="YYYY-MM-DD" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="性别">
              <el-select v-model="form.gender" placeholder="请选择" style="width: 100%">
                <el-option v-for="g in GENDER_OPTIONS" :key="g" :label="g" :value="g" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="所属部门" required>
              <el-select v-model="form.departmentId" placeholder="请选择" style="width: 100%">
                <el-option v-for="d in departmentOptions" :key="d.id" :label="d.name" :value="d.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="职务">
              <el-input v-model="form.position" placeholder="请输入" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="角色" required>
              <el-select v-model="form.roleIds" multiple placeholder="请选择（可多选）" style="width: 100%">
                <el-option v-for="r in roleOptions" :key="r.id" :label="r.name" :value="r.id" />
              </el-select>
              <div class="form-tip">一个员工可拥有一个或多个角色，不同角色拥有不同权限</div>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="账号状态">
              <el-switch v-model="form.accountStatus" :active-value="1" :inactive-value="0" active-text="正常" inactive-text="禁用" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="备注">
              <el-input v-model="form.remark" type="textarea" :rows="3" placeholder="请输入" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">返回</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import { GENDER_OPTIONS } from '@/config/org-data'
import {
  listEmployees, createEmployee, updateEmployee, deleteEmployee,
  listRoles, listDepartments
} from '@/api/system'

const keyword = ref('')
const deptFilter = ref('')
const dialogVisible = ref(false)
const isEdit = ref(false)
const loading = ref(false)
const submitting = ref(false)

const employees = ref([])
const roleOptions = ref([])
const departmentOptions = ref([])

const form = reactive({
  id: null, name: '', employeeNo: '', phone: '', password: '', email: '',
  wechat: '', birth: '', gender: '', departmentId: null, position: '', roleIds: [],
  accountStatus: 1, remark: ''
})

const filteredEmployees = computed(() => {
  return employees.value.filter((e) => {
    const matchKeyword = !keyword.value ||
      e.name.includes(keyword.value) || e.employeeNo.includes(keyword.value)
    const matchDept = !deptFilter.value || e.department === deptFilter.value
    return matchKeyword && matchDept
  })
})

const loadData = async () => {
  loading.value = true
  try {
    const res = await listEmployees()
    employees.value = res.data || []
  } finally {
    loading.value = false
  }
}

const loadOptions = async () => {
  const [roleRes, deptRes] = await Promise.all([listRoles(), listDepartments()])
  roleOptions.value = roleRes.data || []
  departmentOptions.value = flattenDept(deptRes.data || [])
}

// 把部门树拍平为下拉选项
const flattenDept = (tree, depth = 0) => {
  const result = []
  tree.forEach((node) => {
    result.push({ id: node.id, name: '　'.repeat(depth) + node.name })
    if (node.children && node.children.length) {
      result.push(...flattenDept(node.children, depth + 1))
    }
  })
  return result
}

const openDialog = (row) => {
  if (row) {
    isEdit.value = true
    Object.assign(form, {
      id: row.id,
      name: row.name,
      employeeNo: row.employeeNo,
      phone: row.phone || '',
      password: '',
      email: row.email || '',
      wechat: row.wechat || '',
      birth: row.birth || '',
      gender: row.gender || '',
      departmentId: row.departmentId || null,
      position: row.position || '',
      roleIds: (row.roles || []).map((r) => r.id),
      accountStatus: row.accountStatus === 0 ? 0 : 1,
      remark: row.remark || ''
    })
  } else {
    isEdit.value = false
    Object.assign(form, {
      id: null, name: '', employeeNo: '', phone: '', password: '', email: '',
      wechat: '', birth: '', gender: '', departmentId: null, position: '', roleIds: [],
      accountStatus: 1, remark: ''
    })
  }
  dialogVisible.value = true
}

const submitForm = async () => {
  if (!form.name || !form.phone || !form.departmentId || !form.roleIds.length) {
    ElMessage.warning('请填写完整的必填信息（姓名、手机号、部门、角色）')
    return
  }
  if (!isEdit.value && !form.password) {
    ElMessage.warning('新增员工请设置初始密码')
    return
  }

  const payload = {
    name: form.name,
    employeeNo: form.employeeNo || null,
    phone: form.phone,
    password: form.password || null,
    email: form.email || null,
    wechat: form.wechat || null,
    birth: form.birth || null,
    gender: form.gender || null,
    departmentId: form.departmentId,
    position: form.position || null,
    roleIds: form.roleIds,
    accountStatus: form.accountStatus,
    remark: form.remark || null
  }

  submitting.value = true
  try {
    if (isEdit.value) {
      await updateEmployee(form.id, payload)
      ElMessage.success('员工信息已更新')
    } else {
      await createEmployee(payload)
      ElMessage.success('员工已添加')
    }
    dialogVisible.value = false
    await loadData()
  } finally {
    submitting.value = false
  }
}

const handleDelete = async (row) => {
  await ElMessageBox.confirm(`确定删除员工「${row.name}」吗？`, '提示', {
    type: 'warning',
    confirmButtonText: '删除',
    cancelButtonText: '取消'
  })
  await deleteEmployee(row.id)
  ElMessage.success('已删除')
  await loadData()
}

onMounted(() => {
  loadData()
  loadOptions()
})
</script>

<style scoped>
.toolbar { display: flex; gap: 12px; margin-bottom: 16px; }
.pager { margin-top: 16px; justify-content: flex-end; }
.role-tag { margin-right: 6px; }

.section-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 16px;
  padding-bottom: 8px;
  border-bottom: 1px solid #f0f2f5;
}

.form-tip {
  font-size: 12px;
  color: #909399;
  line-height: 1.5;
  margin-top: 4px;
}
</style>
