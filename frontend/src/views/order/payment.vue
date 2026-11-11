<template>
  <div class="page">
    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="keyword" placeholder="搜索合同编号 / 客户" :prefix-icon="Search" clearable style="width: 240px" @keyup.enter="load" />
        <el-select v-model="status" placeholder="回款状态" clearable style="width: 140px" @change="load">
          <el-option label="待回款" value="待回款" />
          <el-option label="部分回款" value="部分回款" />
          <el-option label="已回款" value="已回款" />
          <el-option label="已逾期" value="已逾期" />
        </el-select>
        <el-button type="primary" :icon="Plus" @click="openDialog()">登记回款</el-button>
      </div>

      <el-table :data="payments" stripe v-loading="loading">
        <el-table-column prop="contractNo" label="合同编号" width="160" />
        <el-table-column prop="customer" label="客户" min-width="160" />
        <el-table-column prop="total" label="应收金额" width="120">
          <template #default="{ row }"><span class="amount">¥{{ row.total }}万</span></template>
        </el-table-column>
        <el-table-column prop="received" label="已回款" width="120">
          <template #default="{ row }">¥{{ row.received }}万</template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }"><el-tag :type="statusType(row.status)" size="small">{{ row.status }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="dueDate" label="应回款日" width="130" />
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" link @click="openDialog(row)">编辑</el-button>
            <el-button size="small" type="danger" link @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination class="pager" background layout="total, prev, pager, next" :total="total" :page-size="10" />
    </el-card>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑回款' : '登记回款'" width="520px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="合同编号" prop="contractNo">
          <el-input v-model="form.contractNo" placeholder="请输入合同编号" />
        </el-form-item>
        <el-form-item label="客户">
          <el-input v-model="form.customerName" placeholder="请输入客户名称" />
        </el-form-item>
        <el-form-item label="应收金额">
          <el-input-number v-model="form.total" :min="0" :precision="0" style="width: 100%" />
        </el-form-item>
        <el-form-item label="已回款">
          <el-input-number v-model="form.received" :min="0" :precision="0" style="width: 100%" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status" placeholder="请选择状态" style="width: 100%">
            <el-option label="待回款" value="待回款" />
            <el-option label="部分回款" value="部分回款" />
            <el-option label="已回款" value="已回款" />
            <el-option label="已逾期" value="已逾期" />
          </el-select>
        </el-form-item>
        <el-form-item label="应回款日">
          <el-input v-model="form.dueDate" placeholder="如 2026-11-30" />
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
import { listPayments, createPayment, updatePayment, deletePayment } from '@/api/business'

const keyword = ref('')
const status = ref('')
const payments = ref([])
const loading = ref(false)
const total = ref(0)

const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref(null)
const form = reactive({ id: null, contractNo: '', customerName: '', total: 0, received: 0, status: '待回款', dueDate: '' })
const rules = { contractNo: [{ required: true, message: '请输入合同编号', trigger: 'blur' }] }

const load = async () => {
  loading.value = true
  try {
    const res = await listPayments({ keyword: keyword.value, status: status.value })
    const data = res.data || []
    payments.value = data
    total.value = data.length
  } finally {
    loading.value = false
  }
}

const openDialog = (row) => {
  if (row) {
    Object.assign(form, { id: row.id, contractNo: row.contractNo, customerName: row.customer, total: Number(row.total), received: Number(row.received), status: row.status, dueDate: row.dueDate })
  } else {
    Object.assign(form, { id: null, contractNo: '', customerName: '', total: 0, received: 0, status: '待回款', dueDate: '' })
  }
  dialogVisible.value = true
}

const save = () => {
  formRef.value.validate(async (valid) => {
    if (!valid) return
    saving.value = true
    try {
      const payload = { contractNo: form.contractNo, customerName: form.customerName, total: form.total, received: form.received, status: form.status, dueDate: form.dueDate }
      if (form.id) {
        await updatePayment(form.id, payload)
        ElMessage.success('回款已更新')
      } else {
        await createPayment(payload)
        ElMessage.success('回款已登记')
      }
      dialogVisible.value = false
      load()
    } finally {
      saving.value = false
    }
  })
}

const remove = async (row) => {
  await ElMessageBox.confirm(`确定删除回款记录「${row.contractNo}」吗？`, '提示', { type: 'warning' })
  await deletePayment(row.id)
  ElMessage.success('已删除')
  load()
}

const statusType = (s) => ({ 待回款: 'warning', 部分回款: 'primary', 已回款: 'success', 已逾期: 'danger' }[s] || 'info')

onMounted(load)
</script>

<style scoped>
.toolbar { display: flex; gap: 12px; margin-bottom: 16px; }
.amount { color: #f56c6c; font-weight: 600; }
.pager { margin-top: 16px; justify-content: flex-end; }
</style>
