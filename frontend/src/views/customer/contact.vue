<template>
  <div class="page">
    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="keyword" placeholder="搜索联系人" :prefix-icon="Search" clearable style="width: 240px" @keyup.enter="load" />
        <el-button type="primary" :icon="Plus" @click="openDialog()">新增联系人</el-button>
      </div>

      <el-table :data="pagedRows" stripe v-loading="loading">
        <el-table-column prop="name" label="姓名" width="120" />
        <el-table-column prop="customer" label="所属客户" min-width="180" />
        <el-table-column prop="position" label="职位" width="140" />
        <el-table-column prop="phone" label="电话" width="150" />
        <el-table-column prop="email" label="邮箱" min-width="180" />
        <el-table-column prop="isMain" label="主要联系人" width="110">
          <template #default="{ row }">
            <el-tag v-if="row.isMain" type="success" size="small">是</el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" link @click="openDialog(row)">编辑</el-button>
            <el-button size="small" type="danger" link @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination v-model:current-page="currentPage" class="pager" background layout="total, prev, pager, next" :total="total" :page-size="10" />
    </el-card>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑联系人' : '新增联系人'" width="520px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="姓名" prop="name">
          <el-input v-model="form.name" placeholder="请输入联系人姓名" />
        </el-form-item>
        <el-form-item label="所属客户">
          <el-select v-model="form.customerId" filterable placeholder="请选择客户" style="width: 100%">
            <el-option v-for="c in customerOptions" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="职位">
          <el-input v-model="form.position" placeholder="请输入职位" />
        </el-form-item>
        <el-form-item label="电话">
          <el-input v-model="form.phone" placeholder="请输入电话" />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="form.email" placeholder="请输入邮箱" />
        </el-form-item>
        <el-form-item label="主要联系人">
          <el-switch v-model="form.isMain" :active-value="1" :inactive-value="0" />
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
import { useListPage } from '@/utils/use-list-page'
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import { listContacts, createContact, updateContact, deleteContact } from '@/api/business'
import { listCustomers } from '@/api/business'

const keyword = ref('')
const contacts = ref([])
const customerOptions = ref([])
const loading = ref(false)
const total = ref(0)

const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref(null)
const form = reactive({ id: null, name: '', customerId: null, position: '', phone: '', email: '', isMain: 0 })
const rules = { name: [{ required: true, message: '请输入联系人姓名', trigger: 'blur' }] }

const load = async () => {
  loading.value = true
  try {
    const res = await listContacts(keyword.value)
    const data = res.data || []
    contacts.value = data
    total.value = data.length
  } finally {
    loading.value = false
  }
}

const loadCustomers = async () => {
  const res = await listCustomers({})
  customerOptions.value = res.data || []
}

const openDialog = (row) => {
  if (row) {
    Object.assign(form, { id: row.id, name: row.name, customerId: row.customerId, position: row.position, phone: row.phone, email: row.email, isMain: row.isMain })
  } else {
    Object.assign(form, { id: null, name: '', customerId: null, position: '', phone: '', email: '', isMain: 0 })
  }
  dialogVisible.value = true
}

const save = () => {
  formRef.value.validate(async (valid) => {
    if (!valid) return
    saving.value = true
    try {
      const payload = { name: form.name, customerId: form.customerId, position: form.position, phone: form.phone, email: form.email, isMain: form.isMain }
      if (form.id) {
        await updateContact(form.id, payload)
        ElMessage.success('联系人已更新')
      } else {
        await createContact(payload)
        ElMessage.success('联系人已创建')
      }
      dialogVisible.value = false
      load()
    } finally {
      saving.value = false
    }
  })
}

const remove = async (row) => {
  await ElMessageBox.confirm(`确定删除联系人「${row.name}」吗？`, '提示', { type: 'warning' })
  await deleteContact(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(() => { load(); loadCustomers() })
const { currentPage, pagedRows } = useListPage(contacts, [keyword])
</script>

<style scoped>
.toolbar { display: flex; gap: 12px; margin-bottom: 16px; }
.pager { margin-top: 16px; justify-content: flex-end; }
</style>
