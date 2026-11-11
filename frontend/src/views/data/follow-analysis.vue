<template>
  <div class="page">
    <el-card shadow="never">
      <template #header>
        <div class="page-head">
          <span>客户跟进分析</span>
          <el-radio-group v-model="period" size="small">
            <el-radio-button label="week">本周</el-radio-button>
            <el-radio-button label="month">本月</el-radio-button>
            <el-radio-button label="quarter">本季度</el-radio-button>
          </el-radio-group>
        </div>
      </template>

      <div class="stats-row">
        <div class="stat-card"><div class="label">跟进总次数</div><div class="value">328</div></div>
        <div class="stat-card"><div class="label">人均跟进</div><div class="value">27.3</div></div>
        <div class="stat-card"><div class="label">平均跟进周期</div><div class="value">3.2 天</div></div>
        <div class="stat-card"><div class="label">跟进覆盖率</div><div class="value up">86.5%</div></div>
      </div>

      <div class="charts">
        <div ref="trendRef" class="chart"></div>
        <div ref="methodRef" class="chart"></div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue'
import * as echarts from 'echarts'

const period = ref('month')
const trendRef = ref(null)
const methodRef = ref(null)
let trendChart = null
let methodChart = null

onMounted(() => {
  trendChart = echarts.init(trendRef.value)
  trendChart.setOption({
    title: { text: '跟进次数趋势', left: 'center', textStyle: { fontSize: 14 } },
    tooltip: { trigger: 'axis' },
    grid: { left: 40, right: 20, top: 40, bottom: 30 },
    xAxis: { type: 'category', data: ['第1周', '第2周', '第3周', '第4周'] },
    yAxis: { type: 'value', splitLine: { lineStyle: { color: '#f0f2f5' } } },
    series: [{
      type: 'line', data: [68, 82, 90, 88], smooth: true, symbolSize: 6,
      lineStyle: { color: '#409eff', width: 3 }, itemStyle: { color: '#409eff' },
      areaStyle: { color: 'rgba(64,158,255,0.15)' }
    }]
  })

  methodChart = echarts.init(methodRef.value)
  methodChart.setOption({
    title: { text: '跟进方式分布', left: 'center', textStyle: { fontSize: 14 } },
    tooltip: { trigger: 'item' },
    legend: { bottom: 0 },
    series: [{
      type: 'pie', radius: ['40%', '65%'],
      data: [
        { value: 120, name: '电话沟通' },
        { value: 85, name: '上门拜访' },
        { value: 70, name: '微信沟通' },
        { value: 53, name: '线上会议' }
      ]
    }]
  })

  const resize = () => { trendChart?.resize(); methodChart?.resize() }
  window.addEventListener('resize', resize)
  onBeforeUnmount(() => {
    window.removeEventListener('resize', resize)
    trendChart?.dispose(); methodChart?.dispose()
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
.charts { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; }
.chart { height: 320px; }
@media (max-width: 1100px) { .stats-row, .charts { grid-template-columns: 1fr 1fr; } }
</style>
