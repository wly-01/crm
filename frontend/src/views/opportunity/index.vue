<template>
  <div class="page">
    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="keyword" placeholder="搜索商机名称" :prefix-icon="Search" clearable style="width: 240px" @keyup.enter="load" />
        <el-select v-model="stage" placeholder="销售阶段" clearable style="width: 150px" @change="load">
          <el-option v-for="s in stages" :key="s" :label="s" :value="s" />
        </el-select>
        <el-button type="primary" :icon="Plus" @click="openDialog()">新建商机</el-button>
      </div>

      <div class="stage-stats" v-loading="loading">
        <div v-for="s in stageStats" :key="s.name" class="stage-item">
          <div class="stage-name">{{ s.name }}</div>
          <div class="stage-num">{{ s.count }}</div>
          <div class="stage-amount">¥{{ s.amount }}万</div>
        </div>
      </div>

      <el-table :data="opportunities" stripe v-loading="loading">
        <el-table-column prop="name" label="商机名称" min-width="180" />
        <el-table-column prop="customer" label="客户" min-width="150" />
        <el-table-column prop="stage" label="阶段" width="120">
          <template #default="{ row }">
            <el-tag :type="stageType(row.stage)" size="small">{{ row.stage }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="amount" label="预计金额" width="120">
          <template #default="{ row }"><span class="amount">¥{{ row.amount }}万</span></template>
        </el-table-column>
        <el-table-column prop="probability" label="赢单率" width="90">
          <template #default="{ row }">{{ row.probability }}%</template>
        </el-table-column>
        <el-table-column prop="owner" label="负责人" width="100" />
        <el-table-column prop="expectTime" label="预计成交" width="120" />
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" link @click="openDialog(row)">编辑</el-button>
            <el-button size="small" type="danger" link @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination class="pager" background layout="total, prev, pager, next" :total="total" :page-size="10" />
    </el-card>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑商机' : '新建商机'" width="520px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="商机名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入商机名称" />
        </el-form-item>
        <el-form-item label="客户">
          <el-select v-model="form.customerId" filterable placeholder="请选择客户" style="width: 100%" @change="onCustomerChange">
            <el-option v-for="c in customerOptions" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="阶段">
          <el-select v-model="form.stage" placeholder="请选择阶段" style="width: 100%">
            <el-option v-for="s in stages" :key="s" :label="s" :value="s" />
          </el-select>
        </el-form-item>
        <el-form-item label="预计金额">
          <el-input-number v-model="form.amount" :min="0" :precision="0" style="width: 100%" />
        </el-form-item>
        <el-form-item label="赢单率">
          <el-input-number v-model="form.probability" :min="0" :max="100" style="width: 100%" />
        </el-form-item>
        <el-form-item label="负责人">
          <el-input v-model="form.ownerName" placeholder="请输入负责人姓名" />
        </el-form-item>
        <el-form-item label="预计成交">
          <el-input v-model="form.expectTime" placeholder="如 2026-12" />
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
import { listOpportunities, getOpportunityStats, createOpportunity, updateOpportunity, deleteOpportunity } from '@/api/business'
import { listCustomers } from '@/api/business'

const keyword = ref('')
const stage = ref('')
const opportunities = ref([])
const customerOptions = ref([])
const loading = ref(false)
const total = ref(0)

const stages = ['初步接洽', '需求确认', '方案报价', '商务谈判', '赢单', '输单']
const stageStats = ref([])

const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref(null)
const form = reactive({ id: null, name: '', customerId: null, customerName: '', stage: '初步接洽', amount: 0, probability: 50, ownerName: '', expectTime: '' })
const rules = { name: [{ required: true, message: '请输入商机名称', trigger: 'blur' }] }

const load = async () => {
  loading.value = true
  try {
    const res = await listOpportunities({ keyword: keyword.value, stage: stage.value })
    const data = res.data || []
    opportunities.value = data
    total.value = data.length
    const statsRes = await getOpportunityStats()
    stageStats.value = statsRes.data || []
  } finally {
    loading.value = false
  }
}

const loadCustomers = async () => {
  const res = await listCustomers({})
  customerOptions.value = res.data || []
}

const onCustomerChange = (val) => {
  const c = customerOptions.value.find((x) => x.id === val)
  form.customerName = c ? c.name : ''
}

const openDialog = (row) => {
  if (row) {
    Object.assign(form, { id: row.id, name: row.name, customerId: row.customerId, customerName: row.customer, stage: row.stage, amount: Number(row.amount), probability: row.probability, ownerName: row.owner, expectTime: row.expectTime })
  } else {
    Object.assign(form, { id: null, name: '', customerId: null, customerName: '', stage: '初步接洽', amount: 0, probability: 50, ownerName: '', expectTime: '' })
  }
  dialogVisible.value = true
}

const save = () => {
  formRef.value.validate(async (valid) => {
    if (!valid) return
    saving.value = true
    try {
      const payload = { name: form.name, customerId: form.customerId, customerName: form.customerName, stage: form.stage, amount: form.amount, probability: form.probability, ownerName: form.ownerName, expectTime: form.expectTime }
      if (form.id) {
        await updateOpportunity(form.id, payload)
        ElMessage.success('商机已更新')
      } else {
        await createOpportunity(payload)
        ElMessage.success('商机已创建')
      }
      dialogVisible.value = false
      load()
    } finally {
      saving.value = false
    }
  })
}

const remove = async (row) => {
  await ElMessageBox.confirm(`确定删除商机「${row.name}」吗？`, '提示', { type: 'warning' })
  await deleteOpportunity(row.id)
  ElMessage.success('已删除')
  load()
}

const stageType = (s) => ({ 初步接洽: 'info', 需求确认: 'primary', 方案报价: 'warning', 商务谈判: 'danger', 赢单: 'success', 输单: 'info' }[s] || 'info')

onMounted(() => { load(); loadCustomers() })
</script>

<style scoped>
.toolbar { display: flex; gap: 12px; margin-bottom: 16px; }
.stage-stats { display: grid; grid-template-columns: repeat(5, 1fr); gap: 12px; margin-bottom: 20px; }
.stage-item { background: #f8fafc; border-radius: 8px; padding: 14px; text-align: center; }
.stage-name { font-size: 13px; color: #606266; }
.stage-num { font-size: 22px; font-weight: 700; color: #303133; margin-top: 4px; }
.stage-amount { font-size: 12px; color: #409eff; margin-top: 4px; }
.amount { color: #f56c6c; font-weight: 600; }
.pager { margin-top: 16px; justify-content: flex-end; }
@media (max-width: 1100px) { .stage-stats { grid-template-columns: repeat(3, 1fr); } }
</style>
