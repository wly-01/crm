<template>
  <div class="page">
    <el-card shadow="never">
      <div class="toolbar">
        <el-radio-group v-model="tab" @change="load">
          <el-radio-button label="todo">待我审批</el-radio-button>
          <el-radio-button label="done">我已审批</el-radio-button>
          <el-radio-button label="mine">我发起的</el-radio-button>
        </el-radio-group>
        <el-button type="primary" :icon="Plus" @click="dialogVisible = true">发起审批</el-button>
      </div>

      <el-table :data="approvals" stripe v-loading="loading">
        <el-table-column prop="type" label="审批类型" width="120">
          <template #default="{ row }"><el-tag :type="tagType(row.type)" size="small">{{ row.type }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="title" label="审批标题" min-width="220" />
        <el-table-column prop="applicant" label="发起人" width="100" />
        <el-table-column prop="applyTime" label="发起时间" width="160" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }"><el-tag :type="statusType(row.status)" size="small">{{ row.status }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <template v-if="row.status === '审批中'">
              <el-button size="small" type="success" link @click="approve(row, true)">通过</el-button>
              <el-button size="small" type="danger" link @click="approve(row, false)">驳回</el-button>
            </template>
            <el-button v-else size="small" link>查看</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination class="pager" background layout="total, prev, pager, next" :total="total" :page-size="10" />
    </el-card>

    <el-dialog v-model="dialogVisible" title="发起审批" width="520px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="审批类型">
          <el-select v-model="form.type" placeholder="请选择类型" style="width: 100%">
            <el-option label="合同审批" value="合同审批" />
            <el-option label="费用审批" value="费用审批" />
            <el-option label="折扣审批" value="折扣审批" />
          </el-select>
        </el-form-item>
        <el-form-item label="审批标题" prop="title">
          <el-input v-model="form.title" placeholder="请输入审批标题" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { listApprovals, createApproval, approveApproval } from '@/api/business'

const tab = ref('todo')
const approvals = ref([])
const loading = ref(false)
const total = ref(0)

const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref(null)
const form = reactive({ type: '合同审批', title: '' })
const rules = { title: [{ required: true, message: '请输入审批标题', trigger: 'blur' }] }

const load = async () => {
  loading.value = true
  try {
    const res = await listApprovals(tab.value)
    const data = res.data || []
    approvals.value = data
    total.value = data.length
  } finally {
    loading.value = false
  }
}

const save = () => {
  formRef.value.validate(async (valid) => {
    if (!valid) return
    saving.value = true
    try {
      await createApproval({ type: form.type, title: form.title })
      ElMessage.success('审批已发起')
      dialogVisible.value = false
      form.title = ''
      load()
    } finally {
      saving.value = false
    }
  })
}

const approve = async (row, pass) => {
  const action = pass ? '通过' : '驳回'
  await ElMessageBox.confirm(`确定${action}审批「${row.title}」吗？`, '提示', { type: 'warning' })
  await approveApproval(row.id, pass)
  ElMessage.success(`已${action}`)
  load()
}

const statusType = (s) => ({ 审批中: 'warning', 已通过: 'success', 已驳回: 'danger' }[s] || 'info')
const tagType = (t) => ({ 合同审批: 'danger', 费用审批: 'warning', 折扣审批: 'primary' }[t] || 'info')

onMounted(load)
</script>

<style scoped>
.toolbar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.pager { margin-top: 16px; justify-content: flex-end; }
</style>
