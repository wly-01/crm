<template>
 <div class="contract-approval-page">
  <header><div><h1>合同审批</h1><p>查看合同申请、当前审批节点和历史处理记录。</p></div><el-button @click="router.push('/approval/orders')">前往订单审批</el-button><el-button @click="rulesVisible=true">审批规则</el-button><el-button type="primary" @click="router.push('/order/contract')">前往合同管理</el-button></header>
  <el-card shadow="never"><ContractApprovals/></el-card>
  <el-drawer v-model="rulesVisible" title="审批规则与配置" size="95%" destroy-on-close><ApprovalAdvanced v-if="rulesVisible"/></el-drawer>
 </div>
</template>
<script setup>
import {ref} from 'vue'
import {useRouter} from 'vue-router'
import ContractApprovals from './ContractApprovals.vue'
import ApprovalAdvanced from './ApprovalAdvanced.vue'
const router=useRouter(),rulesVisible=ref(false)
</script>
<style scoped>
header{display:flex;align-items:center;gap:12px;margin-bottom:24px;flex-wrap:wrap}header>div{flex:1;min-width:240px}h1{font-size:28px;margin:0 0 12px}p{color:#8793a6;margin:0}
</style>
