<template>
  <div class="page">
    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="keyword" placeholder="搜索合同编号 / 客户" :prefix-icon="Search" clearable style="width: 240px" @keyup.enter="load" />
        <el-select v-model="status" placeholder="合同状态" clearable style="width: 140px" @change="load">
          <el-option label="待签署" value="待签署" />
          <el-option label="执行中" value="执行中" />
          <el-option label="已完成" value="已完成" />
          <el-option label="已终止" value="已终止" />
        </el-select>
        <el-button type="primary" :icon="Plus" @click="openDialog()">新建合同</el-button>
      </div>

      <el-table :data="pagedRows" stripe v-loading="loading">
        <el-table-column prop="no" label="合同编号" width="160" />
        <el-table-column prop="customer" label="客户" min-width="160" />
        <el-table-column prop="amount" label="合同金额" width="130">
          <template #default="{ row }"><span class="amount">¥{{ row.amount }}</span></template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }"><el-tag :type="statusType(row.status)" size="small">{{ row.status }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="signDate" label="签署日期" width="130" />
        <el-table-column prop="owner" label="负责人" width="100" />
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" link @click="attachmentId=row.id;attachmentsVisible=true">附件</el-button><el-button size="small" type="primary" link @click="openDialog(row)">编辑</el-button>
            <el-button size="small" type="danger" link @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination v-model:current-page="currentPage" class="pager" background layout="total, prev, pager, next" :total="total" :page-size="10" />
    </el-card>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑合同' : '新建合同'" width="520px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="合同编号" prop="no">
          <el-input v-model="form.no" placeholder="请输入合同编号" />
        </el-form-item>
        <el-form-item label="客户">
          <el-select v-model="form.customerId" filterable placeholder="请选择客户" style="width: 100%" @change="onCustomerChange">
            <el-option v-for="c in customerOptions" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="合同金额">
          <el-input-number v-model="form.amount" :min="0" :precision="2" style="width: 100%" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status" placeholder="请选择状态" style="width: 100%">
            <el-option label="待签署" value="待签署" />
            <el-option label="执行中" value="执行中" />
            <el-option label="已完成" value="已完成" />
            <el-option label="已终止" value="已终止" />
          </el-select>
        </el-form-item>
        <el-form-item label="签署日期">
          <el-input v-model="form.signDate" placeholder="如 2026-11-02" />
        </el-form-item>
        <el-form-item label="负责人">
          <el-input v-model="form.ownerName" placeholder="请输入负责人姓名" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
<el-drawer v-model="attachmentsVisible" title="合同扫描件与业务附件" size="95%" destroy-on-close><BusinessAttachments v-if="attachmentsVisible" target-type="CONTRACT" :target-id="attachmentId"/></el-drawer>
</template>

<script setup>
import { useListPage } from '@/utils/use-list-page'
import { ref, reactive, onMounted } from 'vue'
import {getUser} from '@/utils/auth'
import {hasPermission} from '@/utils/permission'
import BusinessAttachments from '@/components/BusinessAttachments.vue'
const attachmentsVisible=ref(false),attachmentId=ref()
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import { listContracts, createContract, updateContract, deleteContract } from '@/api/business'
import { listCustomers } from '@/api/business'

const keyword = ref('')
const status = ref('')
const contracts = ref([])
const customerOptions = ref([])
const loading = ref(false)
const total = ref(0)

const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref(null)
const form = reactive({ id: null, no: '', customerId: null, customerName: '', amount: 0, status: '待签署', signDate: '', ownerName: '' })
const rules = { no: [{ required: true, message: '请输入合同编号', trigger: 'blur' }] }

const load = async () => {
  loading.value = true
  try {
    const res = await listContracts({ keyword: keyword.value, status: status.value })
    const data = res.data || []
    contracts.value = data
    total.value = data.length
  } finally {
    loading.value = false
  }
}

const loadCustomers = async () => {
  if(!hasPermission(getUser(),'customer'))return
  const res = await listCustomers({})
  customerOptions.value = res.data || []
}

const onCustomerChange = (val) => {
  const c = customerOptions.value.find((x) => x.id === val)
  form.customerName = c ? c.name : ''
}

const openDialog = (row) => {
  if (row) {
    Object.assign(form, { id: row.id, no: row.no, customerId: row.customerId, customerName: row.customer, amount: Number(row.amount), status: row.status, signDate: row.signDate, ownerName: row.owner })
  } else {
    Object.assign(form, { id: null, no: '', customerId: null, customerName: '', amount: 0, status: '待签署', signDate: '', ownerName: '' })
  }
  dialogVisible.value = true
}

const save = () => {
  formRef.value.validate(async (valid) => {
    if (!valid) return
    saving.value = true
    try {
      const payload = { no: form.no, customerId: form.customerId, customerName: form.customerName, amount: form.amount, status: form.status, signDate: form.signDate, ownerName: form.ownerName }
      if (form.id) {
        await updateContract(form.id, payload)
        ElMessage.success('合同已更新')
      } else {
        await createContract(payload)
        ElMessage.success('合同已创建')
      }
      dialogVisible.value = false
      load()
    } finally {
      saving.value = false
    }
  })
}

const remove = async (row) => {
  await ElMessageBox.confirm(`确定删除合同「${row.no}」吗？`, '提示', { type: 'warning' })
  await deleteContract(row.id)
  ElMessage.success('已删除')
  load()
}

const statusType = (s) => ({ 待签署: 'warning', 执行中: 'primary', 已完成: 'success', 已终止: 'info' }[s] || 'info')

onMounted(() => { load(); loadCustomers() })
const { currentPage, pagedRows } = useListPage(contracts, [keyword, status])
</script>

<style scoped>
.toolbar { display: flex; gap: 12px; margin-bottom: 16px; }
.amount { color: #f56c6c; font-weight: 600; }
.pager { margin-top: 16px; justify-content: flex-end; }
</style>
