<template>
  <div class="page">
    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="keyword" placeholder="搜索线索名称 / 联系方式" :prefix-icon="Search" clearable style="width: 240px" @keyup.enter="load" />
        <el-select v-model="source" placeholder="来源" clearable style="width: 140px" @change="load">
          <el-option label="官网咨询" value="官网咨询" />
          <el-option label="展会" value="展会" />
          <el-option label="广告投放" value="广告投放" />
          <el-option label="转介绍" value="转介绍" />
        </el-select>
        <el-button type="primary" :icon="Plus" @click="openDialog()">新建线索</el-button>
      </div>

      <el-table :data="leads" stripe v-loading="loading">
        <el-table-column prop="name" label="线索名称" min-width="160" />
        <el-table-column prop="company" label="公司" min-width="160" />
        <el-table-column prop="contact" label="联系方式" width="140" />
        <el-table-column prop="source" label="来源" width="110" />
        <el-table-column prop="status" label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" size="small">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="ownerName" label="负责人" width="100" />
        <el-table-column prop="createTime" label="创建时间" width="160" />
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" link @click="openDialog(row)">编辑</el-button>
            <el-button size="small" type="success" link @click="convert(row)">转为客户</el-button>
            <el-button size="small" type="warning" link @click="toPool(row)">入池</el-button>
            <el-button size="small" type="danger" link @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination class="pager" background layout="total, prev, pager, next" :total="total" :page-size="pageSize" :current-page="page" @current-change="onPage" />
    </el-card>

    <!-- 新建/编辑弹窗 -->
    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑线索' : '新建线索'" width="520px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="线索名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入线索名称" />
        </el-form-item>
        <el-form-item label="公司">
          <el-input v-model="form.company" placeholder="请输入公司名称" />
        </el-form-item>
        <el-form-item label="联系方式">
          <el-input v-model="form.contact" placeholder="请输入联系方式" />
        </el-form-item>
        <el-form-item label="来源">
          <el-select v-model="form.source" placeholder="请选择来源" style="width: 100%">
            <el-option label="官网咨询" value="官网咨询" />
            <el-option label="展会" value="展会" />
            <el-option label="广告投放" value="广告投放" />
            <el-option label="转介绍" value="转介绍" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status" placeholder="请选择状态" style="width: 100%">
            <el-option label="新线索" value="新线索" />
            <el-option label="已联系" value="已联系" />
            <el-option label="已转化" value="已转化" />
          </el-select>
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
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import { listLeads, createLead, updateLead, deleteLead, leadToPool } from '@/api/business'
import { createCustomer } from '@/api/business'

const route = useRoute()
const keyword = ref('')
const source = ref('')
const leads = ref([])
const loading = ref(false)
const total = ref(0)
const page = ref(1)
const pageSize = 10

const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref(null)
const form = reactive({ id: null, name: '', company: '', contact: '', source: '', status: '新线索', ownerName: '', remark: '' })
const rules = { name: [{ required: true, message: '请输入线索名称', trigger: 'blur' }] }

const load = async () => {
  loading.value = true
  try {
    const res = await listLeads({ keyword: keyword.value, source: source.value })
    const data = res.data || []
    leads.value = data
    total.value = data.length
  } finally {
    loading.value = false
  }
}

const onPage = (p) => { page.value = p }

const openDialog = (row) => {
  if (row) {
    Object.assign(form, { id: row.id, name: row.name, company: row.company, contact: row.contact, source: row.source, status: row.status, ownerName: row.ownerName, remark: row.remark })
  } else {
    Object.assign(form, { id: null, name: '', company: '', contact: '', source: '', status: '新线索', ownerName: '', remark: '' })
  }
  dialogVisible.value = true
}

const save = () => {
  formRef.value.validate(async (valid) => {
    if (!valid) return
    saving.value = true
    try {
      const payload = { name: form.name, company: form.company, contact: form.contact, source: form.source, status: form.status, ownerName: form.ownerName, remark: form.remark }
      if (form.id) {
        await updateLead(form.id, payload)
        ElMessage.success('线索已更新')
      } else {
        await createLead(payload)
        ElMessage.success('线索已创建')
      }
      dialogVisible.value = false
      load()
    } finally {
      saving.value = false
    }
  })
}

const convert = async (row) => {
  await ElMessageBox.confirm(`确定将线索「${row.name}」转为客户吗？`, '提示', { type: 'info' })
  try {
    await createCustomer({ name: row.name, contact: row.contact, phone: row.contact, source: undefined, ownerName: row.ownerName, remark: '由线索转化' })
    await updateLead(row.id, { name: row.name, company: row.company, contact: row.contact, source: row.source, status: '已转化', ownerName: row.ownerName, remark: row.remark })
    ElMessage.success('已转为客户')
    load()
  } catch (e) { /* 已提示 */ }
}

const toPool = async (row) => {
  const { value } = await ElMessageBox.prompt('请输入转入线索池的原因', '转入线索池', { inputValue: '无人跟进超期', confirmButtonText: '确定', cancelButtonText: '取消' })
  await leadToPool(row.id, value)
  ElMessage.success('已转入线索池')
  load()
}

const remove = async (row) => {
  await ElMessageBox.confirm(`确定删除线索「${row.name}」吗？`, '提示', { type: 'warning' })
  await deleteLead(row.id)
  ElMessage.success('已删除')
  load()
}

const statusType = (s) => ({ 新线索: 'primary', 已联系: 'warning', 已转化: 'success' }[s] || 'info')

onMounted(() => {
  // 从全局搜索跳转过来时，读取 query 中的关键词
  if (route.query.keyword) {
    keyword.value = String(route.query.keyword)
  }
  load()
})
</script>

<style scoped>
.toolbar { display: flex; gap: 12px; margin-bottom: 16px; }
.pager { margin-top: 16px; justify-content: flex-end; }
</style>
