<template>
  <div class="page">
    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="keyword" placeholder="搜索跟进内容" :prefix-icon="Search" clearable style="width: 240px" @keyup.enter="load" />
        <el-button type="primary" :icon="Plus" @click="dialogVisible = true">新增跟进</el-button>
      </div>

      <el-timeline v-loading="loading">
        <el-timeline-item
          v-for="f in follows"
          :key="f.id"
          :timestamp="f.time"
          placement="top"
          :type="methodType(f.method).type"
        >
          <div class="follow-card">
            <div class="follow-head">
              <span class="follow-customer">{{ f.customer }}</span>
              <el-tag :type="methodType(f.method).tag" size="small">{{ f.method }}</el-tag>
              <span class="follow-owner">{{ f.owner }}</span>
            </div>
            <p class="follow-content">{{ f.content }}</p>
          </div>
        </el-timeline-item>
      </el-timeline>
    </el-card>

    <el-dialog v-model="dialogVisible" title="新增跟进" width="520px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="所属客户">
          <el-select v-model="form.customerId" filterable placeholder="请选择客户" style="width: 100%">
            <el-option v-for="c in customerOptions" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="跟进方式">
          <el-select v-model="form.method" placeholder="请选择跟进方式" style="width: 100%">
            <el-option label="电话沟通" value="电话沟通" />
            <el-option label="上门拜访" value="上门拜访" />
            <el-option label="线上会议" value="线上会议" />
            <el-option label="微信沟通" value="微信沟通" />
          </el-select>
        </el-form-item>
        <el-form-item label="跟进内容" prop="content">
          <el-input v-model="form.content" type="textarea" :rows="4" placeholder="请输入跟进内容" />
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
import { ElMessage } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import { listFollows, createFollow } from '@/api/business'
import { listCustomers } from '@/api/business'

const keyword = ref('')
const follows = ref([])
const customerOptions = ref([])
const loading = ref(false)

const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref(null)
const form = reactive({ customerId: null, method: '电话沟通', content: '' })
const rules = { content: [{ required: true, message: '请输入跟进内容', trigger: 'blur' }] }

const load = async () => {
  loading.value = true
  try {
    const res = await listFollows(keyword.value)
    follows.value = res.data || []
  } finally {
    loading.value = false
  }
}

const loadCustomers = async () => {
  const res = await listCustomers({})
  customerOptions.value = res.data || []
}

const save = () => {
  formRef.value.validate(async (valid) => {
    if (!valid) return
    saving.value = true
    try {
      await createFollow({ customerId: form.customerId, method: form.method, content: form.content })
      ElMessage.success('跟进已记录')
      dialogVisible.value = false
      form.content = ''
      form.customerId = null
      load()
    } finally {
      saving.value = false
    }
  })
}

const methodType = (m) => {
  const map = { 电话沟通: { type: 'primary', tag: 'primary' }, 上门拜访: { type: 'success', tag: 'success' }, 线上会议: { type: 'warning', tag: 'warning' }, 微信沟通: { type: 'info', tag: 'info' } }
  return map[m] || { type: 'info', tag: 'info' }
}

onMounted(() => { load(); loadCustomers() })
</script>

<style scoped>
.toolbar { display: flex; gap: 12px; margin-bottom: 16px; }
.follow-card { background: #f8fafc; border-radius: 8px; padding: 14px 16px; }
.follow-head { display: flex; align-items: center; gap: 10px; }
.follow-customer { font-weight: 600; color: #303133; }
.follow-owner { margin-left: auto; font-size: 12px; color: #909399; }
.follow-content { margin-top: 8px; font-size: 13px; color: #606266; line-height: 1.6; }
</style>
