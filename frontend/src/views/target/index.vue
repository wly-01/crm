<template>
  <div class="page">
    <!-- 顶部概览 -->
    <div class="overview-row">
      <div class="overview-card">
        <div class="ov-label">年度总目标</div>
        <div class="ov-value">¥1,500万</div>
        <div class="ov-sub">已完成 ¥1,286万 · 85.7%</div>
      </div>
      <div class="overview-card">
        <div class="ov-label">本季度目标</div>
        <div class="ov-value">¥480万</div>
        <div class="ov-sub">已完成 ¥390万 · 81.3%</div>
      </div>
      <div class="overview-card">
        <div class="ov-label">本月目标</div>
        <div class="ov-value">¥150万</div>
        <div class="ov-sub">已完成 ¥128.6万 · 85.7%</div>
      </div>
    </div>

    <el-card shadow="never">
      <template #header>
        <div class="card-head">
          <span>目标管理</span>
          <el-button type="primary" :icon="Plus" @click="dialogVisible = true">新增目标</el-button>
        </div>
      </template>

      <el-table :data="targets" stripe>
        <el-table-column prop="period" label="周期" width="120">
          <template #default="{ row }">
            <el-tag size="small">{{ row.period }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="name" label="目标名称" min-width="180" />
        <el-table-column prop="department" label="归属部门" width="140" />
        <el-table-column prop="owner" label="负责人" width="100" />
        <el-table-column prop="target" label="目标金额" width="120">
          <template #default="{ row }">
            <span class="amount">¥{{ row.target }}万</span>
          </template>
        </el-table-column>
        <el-table-column prop="actual" label="已完成" width="120">
          <template #default="{ row }">¥{{ row.actual }}万</template>
        </el-table-column>
        <el-table-column label="完成进度" min-width="200">
          <template #default="{ row }">
            <div class="progress-cell">
              <el-progress :percentage="row.percent" :color="progressColor(row.percent)" :stroke-width="12" />
              <span class="percent-text">{{ row.percent }}%</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="deadline" label="截止日期" width="120" />
        <el-table-column label="操作" width="140" fixed="right">
          <template #default>
            <el-button size="small" type="primary" link>编辑</el-button>
            <el-button size="small" type="danger" link>删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" title="新增目标" width="480px">
      <el-form label-width="90px">
        <el-form-item label="目标名称"><el-input placeholder="请输入目标名称" /></el-form-item>
        <el-form-item label="周期">
          <el-select style="width: 100%" placeholder="请选择周期">
            <el-option label="月度" value="月度" />
            <el-option label="季度" value="季度" />
            <el-option label="年度" value="年度" />
          </el-select>
        </el-form-item>
        <el-form-item label="归属部门">
          <el-select style="width: 100%" placeholder="请选择部门">
            <el-option label="销售一部" value="销售一部" />
            <el-option label="销售二部" value="销售二部" />
          </el-select>
        </el-form-item>
        <el-form-item label="负责人"><el-input placeholder="请输入负责人" /></el-form-item>
        <el-form-item label="目标金额"><el-input placeholder="请输入目标金额" /></el-form-item>
        <el-form-item label="截止日期"><el-date-picker type="date" style="width: 100%" placeholder="请选择日期" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">返回</el-button>
        <el-button type="primary" @click="dialogVisible = false">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { Plus } from '@element-plus/icons-vue'

const dialogVisible = ref(false)

const targets = [
  { period: '年度', name: '2026 年销售总目标', department: '销售中心', owner: '林致远', target: 1500, actual: 1286, percent: 86, deadline: '2026-12-31' },
  { period: '季度', name: 'Q4 季度业绩目标', department: '销售中心', owner: '林致远', target: 480, actual: 390, percent: 81, deadline: '2026-12-31' },
  { period: '月度', name: '11 月销售目标', department: '销售一部', owner: '王芳', target: 150, actual: 128.6, percent: 86, deadline: '2026-11-30' },
  { period: '月度', name: '11 月销售目标', department: '销售二部', owner: '张三', target: 130, actual: 92, percent: 71, deadline: '2026-11-30' }
]

const progressColor = (p) => {
  if (p >= 85) return '#67c23a'
  if (p >= 60) return '#409eff'
  return '#e6a23c'
}
</script>

<style scoped>
.overview-row {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
  margin-bottom: 16px;
}

.overview-card {
  background: #fff;
  border-radius: 8px;
  padding: 20px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.04);
}

.ov-label { font-size: 13px; color: #909399; }
.ov-value { font-size: 28px; font-weight: 700; color: #1f2d3d; margin-top: 8px; }
.ov-sub { font-size: 12px; color: #67c23a; margin-top: 6px; }

.card-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 15px;
  font-weight: 600;
  color: #1f2d3d;
}

.amount { color: #f56c6c; font-weight: 600; }

.progress-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.percent-text {
  font-size: 12px;
  color: #606266;
  min-width: 40px;
}

@media (max-width: 1100px) {
  .overview-row { grid-template-columns: 1fr; }
}
</style>
