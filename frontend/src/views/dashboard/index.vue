<template>
  <div class="dashboard">
    <!-- 欢迎区 -->
    <div class="welcome-row">
      <div>
        <h2 class="welcome-title">{{ greeting }}，{{ userName }}</h2>
        <p class="welcome-sub">{{ todayText }} {{ timeText }} · 北京时间（{{ timeSource }}）</p>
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
        <div class="kpi-trend">{{kpi.note}}</div>
      </div>
    </div>

    <!-- 三列模块区 -->
    <div class="tri-row">
      <!-- 待办事项 -->
      <el-card class="tri-card" shadow="never">
        <template #header>
          <div class="card-head">
            <span>待办事项</span>
            <span class="card-head-sub">{{todoStore.data?'共 '+todoStore.data.total+' 项待处理':'正在读取待办'}}</span>
          </div>
        </template>
        <div
          v-for="(todo, i) in todos"
          :key="todo.key"
          class="todo-item"
          :class="{ active: todo.overdue }" @click="router.push({path:todo.path,query:todo.query})"
        >
          <div class="todo-main">
            <div class="todo-title">{{todo.type}} · {{todo.title}}</div>
            <div class="todo-sub">{{todo.customer}}</div>
          </div>
          <el-badge
            :value="todo.overdue?'超时':'待处理'"
            :type="todo.overdue ? 'danger' : 'primary'"
          />
        </div>
        <el-empty v-if="todoStore.data && !todos.length" description="暂无待处理事项" :image-size="40"/><p v-if="todoStore.error">{{todoStore.error}}</p><div class="todo-footer"><el-button link type="primary" @click="router.push('/todo')">查看全部待办</el-button> · 本人今日记录 {{todoStore.data?.followedToday??'—'}} 次跟进</div>
      </el-card>

      <!-- 日历 -->
      <el-card class="tri-card" shadow="never">
        <template #header>
          <div class="card-head">
            <span>日历</span>
          <span class="card-head-sub">北京时间</span>
          </div>
        </template>
        <div class="calendar-head">
          <span class="cal-month">{{ today.year }}年{{ today.month }}月</span>
          <el-button size="small" link type="primary" @click="refresh">今天</el-button>
        </div>
        <div class="calendar">
          <div class="cal-week">
            <span v-for="w in weekDays" :key="w">{{ w }}</span>
          </div>
          <div class="cal-grid">
            <span
              v-for="(d, index) in calendarDays"
              :key="index"
              class="cal-day"
              :class="{ today: d === today.day }"
            >{{ d }}</span>
          </div>
        </div>
      </el-card>

      <!-- 今日日程 -->
      <el-card class="tri-card" shadow="never">
        <template #header>
          <div class="card-head">
            <span>今日日程</span>
            <span class="card-head-sub">{{schedules.length}} 项已记录联系安排</span>
          </div>
        </template>
        <el-empty v-if="!schedules.length" description="今日暂无已记录的联系安排" :image-size="40"/><div v-for="schedule in schedules" :key="schedule.time" class="schedule-item">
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
            <span class="card-head-sub">{{chartData?.trend.available?'周期合计 ¥'+dashboardMoney(chartData.trend.gross)+' / 日均 ¥'+dashboardMoney(chartData.trend.dailyAverage):'—'}}</span>
          </div>
        </template>
        <div v-loading="chartsLoading"><el-alert v-if="chartsError" :title="chartsError" type="error" :closable="false"/><el-empty v-else-if="!chartsLoading && !chartData?.trend.available" :description="chartData?.trend.reason||'暂无统计数据'" :image-size="50"/><el-empty v-else-if="!chartsLoading && !chartData?.trend.orders" description="所选周期暂无已确认订单" :image-size="50"/><div v-show="chartData?.trend.available && chartData.trend.orders>0" ref="trendRef" class="chart-box"></div></div><p class="chart-note">{{chartData?.start}} 至 {{chartData?.end}} · {{chartData?.trend.note}}</p>
      </el-card>
      <el-card class="chart-card" shadow="never">
        <template #header>
          <div class="card-head">
            <span>销售漏斗</span>
            <span class="card-head-sub">{{chartData?.funnel.available?'新增 '+chartData.funnel.leads+' 条 · 成交率 '+(chartData.funnel.conversionRate==null?'—':chartData.funnel.conversionRate+'%'):'—'}}</span>
          </div>
        </template>
        <div v-loading="chartsLoading"><el-alert v-if="chartsError" :title="chartsError" type="error" :closable="false"/><el-empty v-else-if="!chartsLoading && !chartData?.funnel.available" :description="chartData?.funnel.reason||'暂无统计数据'" :image-size="50"/><el-empty v-else-if="!chartsLoading && !chartData?.funnel.leads" description="所选周期暂无可见新增线索" :image-size="50"/><div v-show="chartData?.funnel.available && chartData.funnel.leads>0" ref="funnelRef" class="chart-box"></div></div><p v-if="chartData?.funnel.available" class="chart-note"><span v-for="stage in chartData.funnel.rows" :key="stage.name" style="display:inline-block;margin-right:12px">{{stage.name}} {{stage.value}}</span></p><p class="chart-note">{{chartData?.funnel.note}}<span v-if="chartData?.funnel.unlinked"> 有 {{chartData.funnel.unlinked}} 条已转化线索缺少可见关联或有效转化时间，未推测后续成交。</span></p>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, nextTick, onMounted, onBeforeUnmount } from 'vue'
import * as echarts from 'echarts'
import { Refresh } from '@element-plus/icons-vue'
import { useUserStore } from '@/store/user'
import {useTodoStore} from '@/store/todos'
import {useRouter} from 'vue-router'
const todoStore=useTodoStore(),router=useRouter()
import request from '@/utils/request'
import { beijingDate, monthDays } from '@/utils/calendar'
import {dashboardMoney,trendOption,funnelOption} from '@/utils/dashboard-charts'

const userStore = useUserStore()
const userName = computed(() => userStore.userInfo?.name || '用户')

const timestamp=ref(Date.now())
const timeSource=ref('正在同步')
let anchor=timestamp.value, anchorTick=performance.now(), tickTimer, syncTimer
let syncing=false
const today=computed(()=>beijingDate(timestamp.value))
const todayText=computed(()=>`${today.value.year} 年 ${today.value.month} 月 ${today.value.day} 日 周${weekDays[today.value.weekday]}`)
const timeText=computed(()=>new Intl.DateTimeFormat('zh-CN',{timeZone:'Asia/Shanghai',hour:'2-digit',minute:'2-digit',second:'2-digit',hourCycle:'h23'}).format(timestamp.value))
const greeting=computed(()=>today.value.hour<6?'凌晨好':today.value.hour<12?'上午好':today.value.hour<18?'下午好':'晚上好')
const calendarDays=computed(()=>monthDays(today.value.year,today.value.month))
const tick=()=>{ timestamp.value=anchor+performance.now()-anchorTick }
async function syncTime() {
  if (syncing) return
  syncing=true
  const start=performance.now()
  try {
    const res=await request.get('/time')
    anchor=res.data.timestamp+(performance.now()-start)/2
    anchorTick=performance.now()
    timeSource.value=res.data.source==='network'?'网络已同步':'服务器时间，待网络校时'
    tick()
  } catch { timeSource.value='网络同步暂不可用'; tick() }
  finally { syncing=false }
}
function resumeClock() { if (!document.hidden) refresh() }
const month = ref('month')
const finance=ref(null)
let financeVersion=0
async function loadFinance(){const version=++financeVersion;finance.value=null;try{const r=await request.get('/sales-orders/accounts/summary',{params:{period:month.value}});if(version===financeVersion)finance.value=r.data}catch{if(version===financeVersion)finance.value=null}}
const refresh = () => {syncTime();loadFinance();loadCharts();todoStore.refresh()}
const kpis=computed(()=>[['订单成交额','payable_amount','本周期确认订单原成交额'],['净销售额','net_amount','扣减对应订单已验收退货'],['实际回款','received_amount','本周期实际收款日期口径'],['实际退款','refunded_amount','本周期退款登记日期口径']].map(([label,key,note])=>({label,value:finance.value?'¥'+Number(finance.value.totals[key]).toLocaleString('zh-CN',{minimumFractionDigits:2,maximumFractionDigits:2}):'—',note})))
watch(month,()=>{loadFinance();loadCharts()})

const todos=computed(()=>(todoStore.data?.items||[]).slice(0,5))
const weekDays = ['日', '一', '二', '三', '四', '五', '六']
const schedules=computed(()=>(todoStore.data?.items||[]).filter(t=>t.type==='客户跟进' && t.dueAt?.slice(0,10)===todoStore.data.today).map(t=>({time:t.dueAt.slice(11,16),type:'client',title:t.customer,place:t.title,tag:t.overdue?'已超时':'待联系',tagType:t.overdue?'danger':'info'})))

const trendRef = ref(null)
const funnelRef = ref(null)
let trendChart = null
let funnelChart = null

const chartData=ref(null),chartsLoading=ref(false),chartsError=ref('')
let chartsVersion=0,businessRefresh
function disposeCharts(){trendChart?.dispose();funnelChart?.dispose();trendChart=funnelChart=null}
async function loadCharts(){const version=++chartsVersion;chartData.value=null;chartsError.value='';chartsLoading.value=true;disposeCharts();try{const result=await request.get('/dashboard/charts',{params:{period:month.value},silent:true});if(version!==chartsVersion)return;chartData.value=result.data;await nextTick();if(version!==chartsVersion)return;renderCharts()}catch(e){if(version===chartsVersion)chartsError.value=e.response?.data?.message||'工作台图表读取失败，请刷新重试'}finally{if(version===chartsVersion)chartsLoading.value=false}}
function renderCharts(){disposeCharts();if(chartData.value?.trend.available && chartData.value.trend.orders>0 && trendRef.value){trendChart=echarts.init(trendRef.value);trendChart.setOption(trendOption(chartData.value.trend))}if(chartData.value?.funnel.available && chartData.value.funnel.leads>0 && funnelRef.value){funnelChart=echarts.init(funnelRef.value);funnelChart.setOption(funnelOption(chartData.value.funnel))}}
function businessChanged(){clearTimeout(businessRefresh);businessRefresh=setTimeout(()=>{if(!document.hidden){loadFinance();loadCharts()}},300)}

const handleResize = () => {
  trendChart?.resize()
  funnelChart?.resize()
}

onMounted(() => {
  loadFinance()
  loadCharts()
  syncTime()
  tickTimer=setInterval(tick,1000)
  syncTimer=setInterval(syncTime,60000)
  document.addEventListener('visibilitychange',resumeClock)
  window.addEventListener('crm:business-changed',businessChanged)
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  chartsVersion++;financeVersion++;clearTimeout(businessRefresh)
  window.removeEventListener('crm:business-changed',businessChanged)
  clearInterval(tickTimer)
  clearInterval(syncTimer)
  document.removeEventListener('visibilitychange',resumeClock)
  window.removeEventListener('resize', handleResize)
  trendChart?.dispose()
  funnelChart?.dispose()
})
</script>

<style scoped>
.chart-note{color:#909399;font-size:12px;line-height:1.7;margin-top:12px}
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
