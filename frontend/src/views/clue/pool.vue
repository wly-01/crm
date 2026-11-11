<template>
  <div class="page">
    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="keyword" placeholder="搜索线索池线索" :prefix-icon="Search" clearable style="width: 240px" @keyup.enter="load" />
        <el-button type="primary" :icon="Refresh" @click="load">刷新</el-button>
      </div>

      <el-alert title="线索池中的线索为公共线索，任何有权限的员工均可领取跟进。" type="info" :closable="false" show-icon class="tip" />

      <el-table :data="pool" stripe v-loading="loading">
        <el-table-column prop="name" label="线索名称" min-width="160" />
        <el-table-column prop="company" label="公司" min-width="160" />
        <el-table-column prop="contact" label="联系方式" width="140" />
        <el-table-column prop="source" label="来源" width="110" />
        <el-table-column prop="enterPoolTime" label="进入线索池时间" width="170" />
        <el-table-column prop="poolReason" label="进入原因" min-width="140" />
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" link @click="claim(row)">领取</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination class="pager" background layout="total, prev, pager, next" :total="total" :page-size="10" />
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Refresh } from '@element-plus/icons-vue'
import { listLeadPool, claimLead } from '@/api/business'

const keyword = ref('')
const pool = ref([])
const loading = ref(false)
const total = ref(0)

const load = async () => {
  loading.value = true
  try {
    const res = await listLeadPool(keyword.value)
    const data = res.data || []
    pool.value = data
    total.value = data.length
  } finally {
    loading.value = false
  }
}

const claim = async (row) => {
  await ElMessageBox.confirm(`确定领取线索「${row.name}」吗？领取后该线索将分配给你跟进。`, '领取线索', { type: 'info' })
  await claimLead(row.id)
  ElMessage.success('领取成功')
  load()
}

onMounted(load)
</script>

<style scoped>
.toolbar { display: flex; gap: 12px; margin-bottom: 16px; }
.tip { margin-bottom: 16px; }
.pager { margin-top: 16px; justify-content: flex-end; }
</style>
