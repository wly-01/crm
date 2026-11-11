<template>
  <div class="page">
    <el-card shadow="never">
      <template #header>
        <div class="page-head">
          <span>销售漏斗分析</span>
          <el-radio-group v-model="period" size="small">
            <el-radio-button label="month">本月</el-radio-button>
            <el-radio-button label="quarter">本季度</el-radio-button>
            <el-radio-button label="year">本年</el-radio-button>
          </el-radio-group>
        </div>
      </template>

      <div class="content">
        <div ref="funnelRef" class="funnel-chart"></div>
        <div class="conversion">
          <h4>阶段转化率</h4>
          <div v-for="c in conversions" :key="c.name" class="conv-item">
            <div class="conv-head">
              <span>{{ c.name }}</span>
              <span class="conv-rate">{{ c.rate }}%</span>
            </div>
            <el-progress :percentage="c.rate" :stroke-width="10" :color="c.color" />
          </div>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue'
import * as echarts from 'echarts'

const period = ref('month')
const funnelRef = ref(null)
let funnelChart = null

const conversions = [
  { name: '线索 → 商机', rate: 45, color: '#409eff' },
  { name: '商机 → 意向客户', rate: 62, color: '#66b1ff' },
  { name: '意向客户 → 报价', rate: 55, color: '#79bbff' },
  { name: '报价 → 成交', rate: 38, color: '#a0cfff' }
]

onMounted(() => {
  funnelChart = echarts.init(funnelRef.value)
  funnelChart.setOption({
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    series: [{
      type: 'funnel',
      left: '10%',
      width: '80%',
      top: 20,
      bottom: 20,
      sort: 'descending',
      gap: 6,
      label: { show: true, position: 'inside', color: '#fff' },
      data: [
        { value: 286, name: '线索' },
        { value: 129, name: '商机' },
        { value: 80, name: '意向客户' },
        { value: 44, name: '报价' },
        { value: 17, name: '成交' }
      ]
    }]
  })

  const resize = () => funnelChart?.resize()
  window.addEventListener('resize', resize)
  onBeforeUnmount(() => {
    window.removeEventListener('resize', resize)
    funnelChart?.dispose()
  })
})
</script>

<style scoped>
.page-head { display: flex; justify-content: space-between; align-items: center; font-weight: 600; }
.content { display: grid; grid-template-columns: 1.2fr 1fr; gap: 24px; align-items: center; }
.funnel-chart { height: 400px; }
.conversion h4 { margin-bottom: 16px; color: #303133; }
.conv-item { margin-bottom: 20px; }
.conv-head { display: flex; justify-content: space-between; font-size: 13px; color: #606266; margin-bottom: 6px; }
.conv-rate { color: #409eff; font-weight: 600; }
@media (max-width: 1100px) { .content { grid-template-columns: 1fr; } }
</style>
