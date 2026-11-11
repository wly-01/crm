<template>
  <div class="page">
    <el-card shadow="never">
      <template #header>
        <div class="page-head">
          <span>客户分析</span>
          <el-radio-group v-model="period" size="small">
            <el-radio-button label="month">本月</el-radio-button>
            <el-radio-button label="quarter">本季度</el-radio-button>
            <el-radio-button label="year">本年</el-radio-button>
          </el-radio-group>
        </div>
      </template>

      <div class="stats-row">
        <div class="stat-card">
          <div class="stat-label">客户总数</div>
          <div class="stat-value">1,248</div>
        </div>
        <div class="stat-card">
          <div class="stat-label">本月新增</div>
          <div class="stat-value up">74</div>
        </div>
        <div class="stat-card">
          <div class="stat-label">A 级客户</div>
          <div class="stat-value">186</div>
        </div>
        <div class="stat-card">
          <div class="stat-label">客户流失率</div>
          <div class="stat-value down">4.2%</div>
        </div>
      </div>

      <div class="charts">
        <div ref="industryRef" class="chart"></div>
        <div ref="regionRef" class="chart"></div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue'
import * as echarts from 'echarts'

const period = ref('month')
const industryRef = ref(null)
const regionRef = ref(null)
let industryChart = null
let regionChart = null

onMounted(() => {
  industryChart = echarts.init(industryRef.value)
  industryChart.setOption({
    title: { text: '客户行业分布', left: 'center', textStyle: { fontSize: 14 } },
    tooltip: { trigger: 'item' },
    legend: { bottom: 0 },
    series: [{
      type: 'pie',
      radius: ['40%', '65%'],
      data: [
        { value: 320, name: '医疗器械' },
        { value: 280, name: '物流运输' },
        { value: 210, name: '教育服务' },
        { value: 180, name: '电子制造' },
        { value: 158, name: '生物医药' },
        { value: 100, name: '其他' }
      ]
    }]
  })

  regionChart = echarts.init(regionRef.value)
  regionChart.setOption({
    title: { text: '客户地区分布', left: 'center', textStyle: { fontSize: 14 } },
    tooltip: { trigger: 'axis' },
    grid: { left: 40, right: 20, top: 40, bottom: 30 },
    xAxis: { type: 'category', data: ['华东', '华南', '华北', '西南', '华中', '西北'] },
    yAxis: { type: 'value', splitLine: { lineStyle: { color: '#f0f2f5' } } },
    series: [{
      type: 'bar',
      data: [420, 350, 210, 120, 90, 58],
      barWidth: 30,
      itemStyle: { color: '#409eff', borderRadius: [4, 4, 0, 0] }
    }]
  })

  const resize = () => { industryChart?.resize(); regionChart?.resize() }
  window.addEventListener('resize', resize)
  onBeforeUnmount(() => {
    window.removeEventListener('resize', resize)
    industryChart?.dispose()
    regionChart?.dispose()
  })
})
</script>

<style scoped>
.page-head { display: flex; justify-content: space-between; align-items: center; font-weight: 600; }
.stats-row { display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px; margin-bottom: 20px; }
.stat-card { background: #f8fafc; border-radius: 8px; padding: 18px; text-align: center; }
.stat-label { font-size: 13px; color: #909399; }
.stat-value { font-size: 26px; font-weight: 700; color: #303133; margin-top: 6px; }
.stat-value.up { color: #67c23a; }
.stat-value.down { color: #f56c6c; }
.charts { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; }
.chart { height: 320px; }
@media (max-width: 1100px) { .stats-row, .charts { grid-template-columns: 1fr 1fr; } }
</style>
