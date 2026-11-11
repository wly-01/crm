<template>
  <div class="page">
    <el-card shadow="never">
      <template #header>
        <div class="page-head">
          <span>合同回款分析</span>
          <el-radio-group v-model="period" size="small">
            <el-radio-button label="month">本月</el-radio-button>
            <el-radio-button label="quarter">本季度</el-radio-button>
            <el-radio-button label="year">本年</el-radio-button>
          </el-radio-group>
        </div>
      </template>

      <div class="stats-row">
        <div class="stat-card"><div class="label">合同总额</div><div class="value">¥1,286万</div></div>
        <div class="stat-card"><div class="label">已回款</div><div class="value up">¥892万</div></div>
        <div class="stat-card"><div class="label">待回款</div><div class="value warn">¥310万</div></div>
        <div class="stat-card"><div class="label">逾期金额</div><div class="value down">¥84万</div></div>
      </div>

      <div class="charts">
        <div ref="barRef" class="chart"></div>
        <div ref="pieRef" class="chart"></div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue'
import * as echarts from 'echarts'

const period = ref('month')
const barRef = ref(null)
const pieRef = ref(null)
let barChart = null
let pieChart = null

onMounted(() => {
  barChart = echarts.init(barRef.value)
  barChart.setOption({
    title: { text: '各月回款情况', left: 'center', textStyle: { fontSize: 14 } },
    tooltip: { trigger: 'axis' },
    legend: { bottom: 0 },
    grid: { left: 50, right: 20, top: 40, bottom: 40 },
    xAxis: { type: 'category', data: ['8月', '9月', '10月', '11月'] },
    yAxis: { type: 'value', splitLine: { lineStyle: { color: '#f0f2f5' } } },
    series: [
      { name: '合同金额', type: 'bar', data: [280, 320, 300, 286], barWidth: 18, itemStyle: { color: '#409eff', borderRadius: [4, 4, 0, 0] } },
      { name: '回款金额', type: 'bar', data: [210, 260, 235, 187], barWidth: 18, itemStyle: { color: '#67c23a', borderRadius: [4, 4, 0, 0] } }
    ]
  })

  pieChart = echarts.init(pieRef.value)
  pieChart.setOption({
    title: { text: '回款状态占比', left: 'center', textStyle: { fontSize: 14 } },
    tooltip: { trigger: 'item' },
    legend: { bottom: 0 },
    series: [{
      type: 'pie', radius: ['40%', '65%'],
      data: [
        { value: 892, name: '已回款' },
        { value: 310, name: '待回款' },
        { value: 84, name: '已逾期' }
      ]
    }]
  })

  const resize = () => { barChart?.resize(); pieChart?.resize() }
  window.addEventListener('resize', resize)
  onBeforeUnmount(() => {
    window.removeEventListener('resize', resize)
    barChart?.dispose(); pieChart?.dispose()
  })
})
</script>

<style scoped>
.page-head { display: flex; justify-content: space-between; align-items: center; font-weight: 600; }
.stats-row { display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px; margin-bottom: 20px; }
.stat-card { background: #f8fafc; border-radius: 8px; padding: 18px; text-align: center; }
.label { font-size: 13px; color: #909399; }
.value { font-size: 24px; font-weight: 700; color: #303133; margin-top: 6px; }
.value.up { color: #67c23a; }
.value.warn { color: #e6a23c; }
.value.down { color: #f56c6c; }
.charts { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; }
.chart { height: 320px; }
@media (max-width: 1100px) { .stats-row, .charts { grid-template-columns: 1fr 1fr; } }
</style>
