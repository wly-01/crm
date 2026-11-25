<template>
  <div class="page">
    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="keyword" placeholder="搜索公海客户" :prefix-icon="Search" clearable style="width: 240px" @keyup.enter="load" />
        <el-button type="primary" :icon="Refresh" @click="load">刷新</el-button>
      </div>

      <el-alert title="公海客户为无人跟进或释放的客户资源，仅有公海访问权限的岗位可查看和领取。" type="info" :closable="false" show-icon class="tip" />

      <el-table :data="pagedRows" stripe v-loading="loading">
        <el-table-column prop="name" label="客户名称" min-width="180" />
        <el-table-column prop="industry" label="行业" width="130" />
        <el-table-column prop="level" label="等级" width="90">
          <template #default="{ row }">
            <el-tag :type="levelType(row.level)" size="small">{{ row.level }} 级</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="enterPoolTime" label="进入公海时间" width="170"  :formatter="dateTimeCell"/>
        <el-table-column prop="poolReason" label="释放原因" min-width="140" />
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" link @click="claim(row)">领取</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination v-model:current-page="currentPage" class="pager" background layout="total, prev, pager, next" :total="total" :page-size="10" />
    </el-card>
  </div>
</template>

<script setup>
import {dateTimeCell} from '@/utils/date-time'
import { useListPage } from '@/utils/use-list-page'
import { ref, onMounted } from 'vue'
import {getUser} from '@/utils/auth'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Refresh } from '@element-plus/icons-vue'
import { listCustomerPool, claimCustomer } from '@/api/business'

const keyword = ref('')
const sea = ref([])
const loading = ref(false)
const total = ref(0)

const load = async () => {
  if(!getUser()?.roleCodes?.some(r=>['ROLE_ADMIN','ROLE_SALES_DIRECTOR','ROLE_SALES_MANAGER','ROLE_SALESPERSON','ROLE_SALES','ROLE_OPERATOR'].includes(r))){sea.value=[];total.value=0;return}
  loading.value = true
  try {
    const res = await listCustomerPool(keyword.value)
    const data = res.data || []
    sea.value = data
    total.value = data.length
  } finally {
    loading.value = false
  }
}

const claim = async (row) => {
  await ElMessageBox.confirm(`确定领取客户「${row.name}」吗？领取后该客户将分配给你跟进。`, '领取客户', { type: 'info' })
  await claimCustomer(row.id)
  ElMessage.success('领取成功')
  load()
}

const levelType = (l) => ({ A: 'danger', B: 'warning', C: 'info' }[l] || 'info')

onMounted(load)
const { currentPage, pagedRows } = useListPage(sea, [keyword])
</script>

<style scoped>
.toolbar { display: flex; gap: 12px; margin-bottom: 16px; }
.tip { margin-bottom: 16px; }
.pager { margin-top: 16px; justify-content: flex-end; }
</style>
