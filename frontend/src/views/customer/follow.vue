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
          :timestamp="formatDateTime(f.time)"
          placement="top"
          :type="methodType(f.method).type"
        >
          <div class="follow-card">
            <div class="follow-head">
              <span class="follow-customer">{{ f.customer || f.lead }}</span>
              <el-tag :type="methodType(f.method).tag" size="small">{{ f.method }}</el-tag>
              <el-tag v-if="f.leadId" size="small" type="info">线索阶段</el-tag><span class="follow-owner">{{ f.owner }}</span>
            </div>
            <p class="follow-content">{{ f.content }}</p><p class="follow-meta">对接人：{{f.contactPerson || '未记录'}} · 跟进结果：{{f.result || '未记录'}}<span v-if="f.nextContactAt"> · 下次跟进：{{formatDateTime(f.nextContactAt)}}</span></p>
          </div>
        </el-timeline-item>
      </el-timeline>
    </el-card>

    <FollowRecordDialog v-model="dialogVisible" :customers="customerOptions" :leads="leadOptions" @saved="load" />
  </div>
</template>

<script setup>
import {formatDateTime} from '@/utils/date-time'
import { ref, onMounted } from 'vue'
import FollowRecordDialog from '@/components/FollowRecordDialog.vue'
import request from '@/utils/request'
import {getUser} from '@/utils/auth'

import { Search, Plus } from '@element-plus/icons-vue'
import { listFollows } from '@/api/business'
import { listCustomers } from '@/api/business'

const leadOptions=ref([])
const keyword = ref('')
const follows = ref([])
const customerOptions = ref([])
const loading = ref(false)

const dialogVisible = ref(false)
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

const methodType = (m) => {
  const map = { 电话沟通: { type: 'primary', tag: 'primary' }, 上门拜访: { type: 'success', tag: 'success' }, 线上会议: { type: 'warning', tag: 'warning' }, 微信沟通: { type: 'info', tag: 'info' } }
  return map[m] || { type: 'info', tag: 'info' }
}

onMounted(async () => { load(); loadCustomers();if(getUser()?.permissions?.includes('clue')){try{leadOptions.value=((await request.get('/leads')).data||[]).filter(l=>l.status!=='已转化'&&!l.inPool)}catch{}} })
</script>

<style scoped>
.toolbar { display: flex; gap: 12px; margin-bottom: 16px; }
.follow-card { background: #f8fafc; border-radius: 8px; padding: 14px 16px; }
.follow-head { display: flex; align-items: center; gap: 10px; }
.follow-customer { font-weight: 600; color: #303133; }
.follow-owner { margin-left: auto; font-size: 12px; color: #909399; }
.follow-content { margin-top: 8px; font-size: 13px; color: #606266; line-height: 1.6; }
</style>
