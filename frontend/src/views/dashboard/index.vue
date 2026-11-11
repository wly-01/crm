<template>
  <div class="dashboard">
    <!-- 欢迎区 -->
    <div class="welcome-row">
      <div>
        <h2 class="welcome-title">晚上好，{{ userName }}</h2>
        <p class="welcome-sub">{{ todayText }} · 今天有 4 项日程待处理</p>
      </div>
      <div class="welcome-actions">
        <el-select v-model="month" style="width: 120px">
          <el-option label="本月" value="month" />
          <el-option label="本季度" value="quarter" />
          <el-option label="本年" value="year" />
        </el-select>
        <el-button :icon="Refresh" @click="refresh">刷新</el-button>
      </div>
    </div>

    <!-- KPI 统计卡片 -->
    <div class="kpi-row">
      <div v-for="kpi in kpis" :key="kpi.label" class="kpi-card">
        <div class="kpi-label">{{ kpi.label }}</div>
        <div class="kpi-value">{{ kpi.value }}</div>
        <div class="kpi-trend" :class="kpi.up ? 'up' : 'down'">
          <el-icon>
            <Top v-if="kpi.up" />
            <Bottom v-else />
          </el-icon>
          {{ kpi.rate }} 较上月
        </div>
      </div>
    </div>

    <!-- 三列模块区 -->
    <div class="tri-row">
      <!-- 待办事项 -->
      <el-card class="tri-card" shadow="never">
        <template #header>
          <div class="card-head">
            <span>待办事项</span>
            <span class="card-head-sub">共 34 项待处理</span>
          </div>
        </template>
        <div
          v-for="(todo, i) in todos"
          :key="todo.title"
          class="todo-item"
          :class="{ active: i === 1 }"
        >
          <div class="todo-main">
            <div class="todo-title">{{ todo.title }}</div>
            <div class="todo-sub">{{ todo.sub }}</div>
          </div>
          <el-badge
            :value="todo.count"
            :type="todo.danger ? 'danger' : 'primary'"
          />
        </div>
        <div class="todo-footer">今日已完成 3 项跟进</div>
      </el-card>

      <!-- 日历 -->
      <el-card class="tri-card" shadow="never">
        <template #header>
          <div class="card-head">
            <span>日历</span>
            <span class="card-head-sub">本月 9 个日程</span>
          </div>
        </template>
        <div class="calendar-head">
          <span class="cal-month">2026年11月</span>
          <el-button size="small" link type="primary">今天</el-button>
        </div>
        <div class="calendar">
          <div class="cal-week">
            <span v-for="w in weekDays" :key="w">{{ w }}</span>
          </div>
          <div class="cal-grid">
            <span
              v-for="d in 30"
              :key="d"
              class="cal-day"
              :class="{ today: d === 10 }"
            >{{ d }}</span>
          </div>
        </div>
      </el-card>

      <!-- 今日日程 -->
      <el-card class="tri-card" shadow="never">
        <template #header>
          <div class="card-head">
            <span>今日日程</span>
            <span class="card-head-sub">4 项</span>
          </div>
        </template>
        <div v-for="schedule in schedules" :key="schedule.time" class="schedule-item">
          <div class="schedule-time">{{ schedule.time }}</div>
          <div class="schedule-dot" :class="schedule.type"></div>
          <div class="schedule-info">
            <div class="schedule-title">{{ schedule.title }}</div>
            <div class="schedule-sub">
              {{ schedule.place }}
              <el-tag size="small" :type="schedule.tagType" class="schedule-tag">
                {{ schedule.tag }}
              </el-tag>
            </div>
          </div>
        </div>
      </el-card>
    </div>

    <!-- 底部图表区 -->
    <div class="chart-row">
      <el-card class="chart-card" shadow="never">
        <template #header>
          <div class="card-head">
            <span>成交金额趋势</span>
            <span class="card-head-sub">近 7 日 / 日均 ¥21.2 万</span>
          </div>
        </template>
        <div ref="trendRef" class="chart-box"></div>
      </el-card>
      <el-card class="chart-card" shadow="never">
        <template #header>
          <div class="card-head">
            <span>销售漏斗</span>
            <span class="card-head-sub">¥19.7M</span>
          </div>
        </template>
        <div ref="funnelRef" class="chart-box"></div>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import * as echarts from 'echarts'
import { Refresh, Top, Bottom } from '@element-plus/icons-vue'
import { useUserStore } from '@/store/user'

const userStore = useUserStore()
const userName = computed(() => userStore.userInfo?.name || '用户')

const todayText = '2026 年 11 月 10 日 周二'
const month = ref('month')
const refresh = () => {}

const kpis = [
  { label: '本月新增线索', value: '286 条', rate: '↑12.4%', up: true },
  { label: '新增客户', value: '74 家', rate: '↑8.1%', up: true },
  { label: '成交金额', value: '¥128.6 万', rate: '↓3.6%', up: false },
  { label: '线索转化率', value: '27.8%', rate: '↑2.2%', up: true }
]

const todos = [
  { title: '待联系线索', sub: '48小时内需首次联系', count: 12 },
  { title: '待跟进客户', sub: '进入下一跟进节点', count: 8 },
  { title: '待联系商机', sub: '商机阶段停滞超期', count: 5 },
  { title: '待审批审批', sub: '合同与费用审批', count: 3 },
  { title: '待处理回款', sub: '2 笔已逾期', count: 6, danger: true }
]

const weekDays = ['日', '一', '二', '三', '四', '五', '六']

const schedules = [
  { time: '09:30', type: 'internal', title: '晨会：销售一部周复盘', place: '三楼会议室', tag: '内部', tagType: 'info' },
  { time: '11:00', type: 'client', title: '恒瑞医疗：合同条款沟通', place: '线上腾讯会议', tag: '客户', tagType: 'danger' },
  { time: '14:30', type: 'opp', title: '远洋物流：二期方案汇报', place: '客户现场', tag: '商机', tagType: 'warning' },
  { time: '16:00', type: 'payment', title: '回款跟进：博雅教育尾款', place: '电话', tag: '回款', tagType: 'success' }
]

const trendRef = ref(null)
const funnelRef = ref(null)
let trendChart = null
let funnelChart = null

const renderCharts = () => {
  if (trendRef.value) {
    trendChart = echarts.init(trendRef.value)
    trendChart.setOption({
      grid: { left: 40, right: 20, top: 20, bottom: 30 },
      xAxis: {
        type: 'category',
        data: ['11/04', '11/05', '11/06', '11/07', '11/08', '11/09', '11/10'],
        axisLine: { lineStyle: { color: '#dcdfe6' } },
        axisTick: { show: false }
      },
      yAxis: {
        type: 'value',
        splitLine: { lineStyle: { color: '#f0f2f5' } },
        axisLabel: { formatter: '{value}万' }
      },
      tooltip: { trigger: 'axis' },
      series: [
        {
          type: 'line',
          data: [16, 22, 18, 26, 24, 30, 28],
          smooth: true,
          symbol: 'circle',
          symbolSize: 6,
          lineStyle: { width: 3, color: '#409eff' },
          itemStyle: { color: '#409eff' },
          areaStyle: {
            color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
              { offset: 0, color: 'rgba(64,158,255,0.25)' },
              { offset: 1, color: 'rgba(64,158,255,0)' }
            ])
          }
        }
      ]
    })
  }

  if (funnelRef.value) {
    funnelChart = echarts.init(funnelRef.value)
    funnelChart.setOption({
      tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
      series: [
        {
          type: 'funnel',
          left: '10%',
          top: 10,
          bottom: 10,
          width: '80%',
          minSize: '20%',
          sort: 'descending',
          gap: 4,
          label: { show: true, position: 'inside', color: '#fff' },
          itemStyle: { borderWidth: 0 },
          data: [
            { value: 120, name: '线索' },
            { value: 80, name: '商机' },
            { value: 50, name: '意向客户' },
            { value: 30, name: '报价' },
            { value: 15, name: '成交' }
          ]
        }
      ]
    })
  }
}

const handleResize = () => {
  trendChart?.resize()
  funnelChart?.resize()
}

onMounted(() => {
  renderCharts()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  trendChart?.dispose()
  funnelChart?.dispose()
})
</script>

<style scoped>
.dashboard {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.welcome-row {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
}

.welcome-title {
  font-size: 22px;
  font-weight: 700;
  color: #1f2d3d;
}

.welcome-sub {
  margin-top: 6px;
  font-size: 13px;
  color: #909399;
}

.welcome-actions {
  display: flex;
  gap: 10px;
}

.kpi-row {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.kpi-card {
  background: #fff;
  border-radius: 8px;
  padding: 20px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.04);
}

.kpi-label {
  font-size: 13px;
  color: #909399;
}

.kpi-value {
  font-size: 26px;
  font-weight: 700;
  color: #1f2d3d;
  margin-top: 8px;
}

.kpi-trend {
  display: flex;
  align-items: center;
  gap: 2px;
  font-size: 12px;
  margin-top: 8px;
}

.kpi-trend.up {
  color: #67c23a;
}

.kpi-trend.down {
  color: #f56c6c;
}

.tri-row {
  display: grid;
  grid-template-columns: 1.2fr 1fr 1fr;
  gap: 16px;
}

.tri-card :deep(.el-card__header) {
  padding: 16px 20px 8px;
  border-bottom: none;
}

.card-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 15px;
  font-weight: 600;
  color: #1f2d3d;
}

.card-head-sub {
  font-size: 12px;
  color: #909399;
  font-weight: 400;
}

.todo-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 12px;
  border-radius: 6px;
  cursor: pointer;
  transition: background 0.2s;
}

.todo-item:hover {
  background: #f5f7fa;
}

.todo-item.active {
  background: #f0f7ff;
}

.todo-title {
  font-size: 14px;
  color: #303133;
}

.todo-sub {
  font-size: 12px;
  color: #909399;
  margin-top: 2px;
}

.todo-footer {
  margin-top: 8px;
  padding-top: 12px;
  border-top: 1px solid #f0f2f5;
  font-size: 12px;
  color: #409eff;
  text-align: center;
}

.calendar-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.cal-month {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

.calendar {
  padding: 0 4px;
}

.cal-week {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  text-align: center;
  font-size: 12px;
  color: #909399;
  margin-bottom: 6px;
}

.cal-grid {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 2px;
}

.cal-day {
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  color: #303133;
  border-radius: 6px;
  cursor: pointer;
}

.cal-day:hover {
  background: #f0f7ff;
}

.cal-day.today {
  background: #409eff;
  color: #fff;
}

.schedule-item {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 12px 0;
  border-bottom: 1px solid #f0f2f5;
}

.schedule-item:last-child {
  border-bottom: none;
}

.schedule-time {
  font-size: 13px;
  color: #606266;
  font-weight: 600;
  min-width: 42px;
}

.schedule-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  margin-top: 5px;
  flex-shrink: 0;
}

.schedule-dot.internal {
  background: #909399;
}

.schedule-dot.client {
  background: #f56c6c;
}

.schedule-dot.opp {
  background: #e6a23c;
}

.schedule-dot.payment {
  background: #67c23a;
}

.schedule-title {
  font-size: 14px;
  color: #303133;
}

.schedule-sub {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: #909399;
  margin-top: 3px;
}

.chart-row {
  display: grid;
  grid-template-columns: 1.6fr 1fr;
  gap: 16px;
}

.chart-card :deep(.el-card__header) {
  padding: 16px 20px 8px;
  border-bottom: none;
}

.chart-box {
  height: 280px;
}

@media (max-width: 1200px) {
  .kpi-row {
    grid-template-columns: repeat(2, 1fr);
  }
  .tri-row,
  .chart-row {
    grid-template-columns: 1fr;
  }
}
</style>
