<template>
  <section class="vip-benefits" v-if="benefits.length">
    <div class="heading"><strong>VIP固定采购权益</strong><el-tag type="warning" size="small">下单自动计算</el-tag></div>
    <div class="rules"><div v-for="p in benefits" :key="p.id" class="rule"><strong>{{p.name}}</strong><p>{{promotionRule(p)}}</p><el-tag size="small" :type="p.enabled?'success':'info'">{{p.enabled?'启用':'已停用'}}</el-tag><span v-if="p.startsAt || p.endsAt" class="period">{{formatDateTime(p.startsAt,'不限')}} ～ {{formatDateTime(p.endsAt,'不限')}}</span></div></div>
    <p>普通商品按VIP折扣与适用的客户专享价择优，不重复打折；套餐沿用套餐价。满减按商品优惠后的金额判断，包含套餐实付金额，同一订单只取一档满减，其他满减也不重复叠加。</p>
    <p>开启客户VIP后，下单自动生效，无需手动勾选；已确认订单仍保留原价格。关闭VIP会取消之后下单的VIP权益。</p>
  </section>
</template>
<script setup>
import {formatDateTime} from '@/utils/date-time'
import {ref,onMounted} from 'vue'
import request from '@/utils/request'
import {promotionRule} from './pricing-display'
const benefits=ref([])
onMounted(async()=>{benefits.value=(await request.get('/pricing/vip-benefits')).data})
</script>
<style scoped>
.vip-benefits{background:#fffaf0;border:1px solid #f5dfb6;border-radius:8px;padding:18px 22px;margin-bottom:22px;color:#775328}.heading{display:flex;gap:15px;align-items:center}.rules{display:flex;gap:18px;flex-wrap:wrap;margin:15px 0}.rule{background:#fff;padding:12px 16px;border-radius:6px;flex:1;min-width:210px}.vip-benefits p{font-size:13px;line-height:1.8;margin:8px 0}.period{font-size:12px;margin-left:8px}
</style>
