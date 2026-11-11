<template>
  <div class="page">
    <el-card shadow="never">
      <template #header>
        <div class="page-head">
          <span>待办事项</span>
          <el-radio-group v-model="tab" size="small">
            <el-radio-button label="today">今日待办</el-radio-button>
            <el-radio-button label="all">全部待办</el-radio-button>
          </el-radio-group>
        </div>
      </template>

      <el-table :data="list" stripe>
        <el-table-column prop="type" label="类型" width="120">
          <template #default="{ row }">
            <el-tag :type="row.tagType" size="small">{{ row.type }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="title" label="待办内容" min-width="240" />
        <el-table-column prop="customer" label="关联客户" width="160" />
        <el-table-column prop="owner" label="负责人" width="100" />
        <el-table-column prop="deadline" label="截止时间" width="160" />
        <el-table-column prop="priority" label="优先级" width="100">
          <template #default="{ row }">
            <span :class="['priority', row.priority]">{{ row.priorityText }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default>
            <el-button size="small" type="primary" link>处理</el-button>
            <el-button size="small" link>忽略</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'

const tab = ref('today')

const list = [
  { type: '联系线索', tagType: 'primary', title: '48小时内首次联系：深圳云启科技', customer: '深圳云启科技', owner: '林致远', deadline: '2026-11-10 18:00', priority: 'high', priorityText: '高' },
  { type: '跟进客户', tagType: 'success', title: '进入下一跟进节点：恒瑞医疗', customer: '恒瑞医疗', owner: '林致远', deadline: '2026-11-10 17:30', priority: 'high', priorityText: '高' },
  { type: '联系商机', tagType: 'warning', title: '商机阶段停滞：远洋物流二期', customer: '远洋物流', owner: '王芳', deadline: '2026-11-11 12:00', priority: 'mid', priorityText: '中' },
  { type: '审批', tagType: 'info', title: '合同审批：博雅教育采购合同', customer: '博雅教育', owner: '林致远', deadline: '2026-11-10 16:00', priority: 'mid', priorityText: '中' },
  { type: '回款', tagType: 'danger', title: '回款逾期 2 笔，请及时跟进', customer: '博雅教育', owner: '赵强', deadline: '已逾期', priority: 'high', priorityText: '高' }
]
</script>

<style scoped>
.page-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 15px;
  font-weight: 600;
  color: #1f2d3d;
}

.priority.high {
  color: #f56c6c;
}

.priority.mid {
  color: #e6a23c;
}
</style>
