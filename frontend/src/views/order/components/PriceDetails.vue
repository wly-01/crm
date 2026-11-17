<template>
  <el-table :data="value.items" size="small" style="margin-top:16px">
    <el-table-column prop="productName" label="产品" min-width="200" />
    <el-table-column prop="bundleName" label="所属套餐" min-width="120" />
    <el-table-column prop="quantity" label="数量" width="85" />
    <el-table-column prop="unit" label="单位" width="65" />
    <el-table-column label="原单价" width="100"><template #default="{row}">¥{{money(row.originalPrice)}}</template></el-table-column>
    <el-table-column label="优惠后单价" width="125"><template #default="{row}">¥{{Number(row.dealPrice).toFixed(4)}}</template></el-table-column>
    <el-table-column label="优惠金额" width="100"><template #default="{row}">¥{{money(row.discountAmount)}}</template></el-table-column>
    <el-table-column label="实付小计" width="110"><template #default="{row}">¥{{money(row.payableAmount)}}</template></el-table-column>
  </el-table>
  <div class="totals"><span>商品原价 ¥{{money(value.originalAmount)}}</span><span>优惠 ¥{{money(value.discountAmount)}}</span><strong>应付 ¥{{money(value.payableAmount)}}</strong></div>
  <p class="hint">整单优惠已分摊到产品，实付小计合计为应付金额；优惠后单价展示四位小数。</p>
  <el-divider content-position="left">优惠明细</el-divider>
  <el-empty v-if="!value.discounts?.length" description="本订单未使用优惠" :image-size="45" />
  <div v-for="(d,i) in value.discounts" :key="i" class="discount">
    <div><strong>{{d.name}}</strong><span v-if="d.productId"> · {{value.items.find(x=>x.productId===d.productId)?.productName}}</span>
      <span class="amount">{{Number(d.amount)<0?'增加':'减免'}} ¥{{money(Math.abs(Number(d.amount)))}}</span>
    </div>
    <p v-if="d.rule" class="hint">{{d.type==='BUNDLE' ? '套餐成交价 ¥'+money(d.rule.price) : promotionRule(d.rule)}}</p>
    <p v-if="d.reason" class="hint">调整原因：{{d.reason}}</p>
  </div>
</template>
<script setup>
import {money,promotionRule} from './pricing-display'
defineProps({value:{type:Object,required:true}})
</script>
<style scoped>
.totals{display:flex;justify-content:flex-end;gap:24px;margin-top:20px}.totals strong{color:#409eff}
.hint{color:#909399;font-size:12px;line-height:1.7}.discount{padding:10px 0;border-bottom:1px solid #ebeef5}.amount{float:right;color:#409eff}
</style>
