<template>
 <el-alert title="填写累计实收数量（不是本批新增数量）。未收齐时仅暂存，不入库、不发起退款；全部收齐后，按合格数量一次入库。不合格品不增加可售库存，退款仍须审批。" type="info" :closable="false"/>
 <el-table :data="items" style="margin:16px 0">
  <el-table-column prop="product_name" label="商品" min-width="150"/>
  <el-table-column prop="quantity" label="应退数量" width="90"/>
  <el-table-column label="累计实收" width="165"><template #default="{row}"><el-input-number v-model="row.receivedQuantity" :min="0" :max="row.quantity" :precision="0" style="width:140px" @change="row.goodQuantity=Math.min(row.goodQuantity||0,row.receivedQuantity||0)"/></template></el-table-column>
  <el-table-column label="合格入库" width="165"><template #default="{row}"><el-input-number v-model="row.goodQuantity" :min="0" :max="row.receivedQuantity||0" :precision="0" style="width:140px"/></template></el-table-column>
  <el-table-column label="不合格" width="85"><template #default="{row}">{{(row.receivedQuantity||0)-(row.goodQuantity||0)}}</template></el-table-column>
  <el-table-column label="未收到" width="85"><template #default="{row}"><el-tag :type="row.quantity>row.receivedQuantity?'warning':'success'">{{row.quantity-(row.receivedQuantity||0)}}</el-tag></template></el-table-column>
 </el-table>
</template>
<script setup>
defineProps({items:{type:Array,required:true}})
</script>
