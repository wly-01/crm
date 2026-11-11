<template>
  <div class="page">
    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="keyword" placeholder="搜索客户名称 / 电话" :prefix-icon="Search" clearable style="width: 240px" @keyup.enter="load" />
        <el-select v-model="level" placeholder="客户等级" clearable style="width: 140px" @change="load">
          <el-option label="A 级" value="A" />
          <el-option label="B 级" value="B" />
          <el-option label="C 级" value="C" />
        </el-select>
        <el-button type="primary" :icon="Plus" @click="openDialog()">新增客户</el-button>
      </div>

      <el-table :data="customers" stripe v-loading="loading">
        <el-table-column prop="name" label="客户名称" min-width="180" />
        <el-table-column prop="level" label="等级" width="90">
          <template #default="{ row }">
            <el-tag :type="levelType(row.level)" size="small">{{ row.level }} 级</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="industry" label="行业" width="130" />
        <el-table-column prop="contact" label="联系人" width="100" />
        <el-table-column prop="phone" label="电话" width="140" />
        <el-table-column prop="ownerName" label="负责人" width="100" />
        <el-table-column prop="lastFollow" label="最近跟进" width="160" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" link @click="openDialog(row)">编辑</el-button>
            <el-button size="small" type="warning" link @click="toPool(row)">放公海</el-button>
            <el-button size="small" type="danger" link @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination class="pager" background layout="total, prev, pager, next" :total="total" :page-size="10" />
    </el-card>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑客户' : '新增客户'" width="520px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="客户名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入客户名称" />
        </el-form-item>
        <el-form-item label="行业">
          <el-input v-model="form.industry" placeholder="请输入所属行业" />
        </el-form-item>
        <el-form-item label="客户等级">
          <el-select v-model="form.level" placeholder="请选择等级" style="width: 100%">
            <el-option label="A 级" value="A" />
            <el-option label="B 级" value="B" />
            <el-option label="C 级" value="C" />
          </el-select>
        </el-form-item>
        <el-form-item label="联系人">
          <el-input v-model="form.contact" placeholder="请输入联系人姓名" />
        </el-form-item>
        <el-form-item label="电话">
          <el-input v-model="form.phone" placeholder="请输入联系电话" />
        </el-form-item>
        <el-form-item label="负责人">
          <el-input v-model="form.ownerName" placeholder="请输入负责人姓名" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="备注信息" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import { listCustomers, createCustomer, updateCustomer, deleteCustomer, customerToPool } from '@/api/business'

const keyword = ref('')
const level = ref('')
const customers = ref([])
const loading = ref(false)
const total = ref(0)

const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref(null)
const form = reactive({ id: null, name: '', industry: '', level: '', contact: '', phone: '', ownerName: '', remark: '' })
const rules = { name: [{ required: true, message: '请输入客户名称', trigger: 'blur' }] }

const load = async () => {
  loading.value = true
  try {
    const res = await listCustomers({ keyword: keyword.value, level: level.value })
    const data = res.data || []
    customers.value = data
    total.value = data.length
  } finally {
    loading.value = false
  }
}

const openDialog = (row) => {
  if (row) {
    Object.assign(form, { id: row.id, name: row.name, industry: row.industry, level: row.level, contact: row.contact, phone: row.phone, ownerName: row.ownerName, remark: row.remark })
  } else {
    Object.assign(form, { id: null, name: '', industry: '', level: '', contact: '', phone: '', ownerName: '', remark: '' })
  }
  dialogVisible.value = true
}

const save = () => {
  formRef.value.validate(async (valid) => {
    if (!valid) return
    saving.value = true
    try {
      const payload = { name: form.name, industry: form.industry, level: form.level, contact: form.contact, phone: form.phone, ownerName: form.ownerName, remark: form.remark }
      if (form.id) {
        await updateCustomer(form.id, payload)
        ElMessage.success('客户已更新')
      } else {
        await createCustomer(payload)
        ElMessage.success('客户已创建')
      }
      dialogVisible.value = false
      load()
    } finally {
      saving.value = false
    }
  })
}

const toPool = async (row) => {
  const { value } = await ElMessageBox.prompt('请输入释放到公海的原因', '放公海', { inputValue: '跟进超期释放', confirmButtonText: '确定', cancelButtonText: '取消' })
  await customerToPool(row.id, value)
  ElMessage.success('已放入公海')
  load()
}

const remove = async (row) => {
  await ElMessageBox.confirm(`确定删除客户「${row.name}」吗？`, '提示', { type: 'warning' })
  await deleteCustomer(row.id)
  ElMessage.success('已删除')
  load()
}

const levelType = (l) => ({ A: 'danger', B: 'warning', C: 'info' }[l] || 'info')

onMounted(load)
</script>

<style scoped>
.toolbar { display: flex; gap: 12px; margin-bottom: 16px; }
.pager { margin-top: 16px; justify-content: flex-end; }
</style>
