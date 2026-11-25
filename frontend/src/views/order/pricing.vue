<template>
 <div class="business-page">
 <BusinessHeader title="优惠与套餐" description="管理民宿用品的客户优惠、固定套餐和VIP权益，查看产品组合、单买价格与实际节省。"><el-button @click="load">刷新</el-button></BusinessHeader>
 <el-card shadow="never"><VipBenefits :key="benefitVersion"/><el-tabs v-model="tab">
  <el-tab-pane label="优惠策略" name="promotion"><el-button v-if="rights.manage" type="primary" @click="editPromotion()">新增优惠策略</el-button>
   <el-table :data="promotions" stripe><el-table-column prop="name" label="名称"/><el-table-column label="使用方式"><template #default="{row}"><el-tag :type="row.benefitCode?'warning':'info'">{{row.benefitCode?'VIP自动权益':'手动选择优惠'}}</el-tag></template></el-table-column><el-table-column label="类型"><template #default="{row}">{{types[row.type]}}</template></el-table-column><el-table-column label="客户范围"><template #default="{row}">{{audiences[row.audience]}}</template></el-table-column><el-table-column label="规则"><template #default="{row}">{{rule(row)}}</template></el-table-column><el-table-column label="有效期" min-width="200"><template #default="{row}">{{formatDateTime(row.startsAt,'不限')}} ～ {{formatDateTime(row.endsAt,'不限')}}</template></el-table-column><el-table-column label="状态"><template #default="{row}">{{row.enabled?'启用':'停用'}}</template></el-table-column><el-table-column v-if="rights.manage" label="操作"><template #default="{row}"><el-button link type="primary" @click="editPromotion(row)">编辑</el-button><el-button v-if="!row.benefitCode" link type="danger" @click="remove('promotions',row)">删除</el-button></template></el-table-column></el-table>
  </el-tab-pane>
  <el-tab-pane label="固定套餐" name="bundle">
   <div class="toolbar"><el-input v-model="bundleSearch" clearable placeholder="搜索套餐名称" style="width:280px"/><el-select v-model="bundleStatus" clearable placeholder="全部状态" style="width:140px"><el-option label="启用" value="enabled"/><el-option label="停用" value="disabled"/></el-select><span class="business-filter-count">共 {{visibleBundles.length}} 个套餐</span><el-button v-if="rights.manage" type="primary" @click="editBundle()">新增套餐</el-button></div>
   <el-empty v-if="!visibleBundles.length" description="暂无符合条件的套餐"/>
   <div class="bundle-grid">
    <article v-for="row in visibleBundles" :key="row.id" class="bundle-card" :class="{inactive:!row.enabled}">
     <div class="bundle-card-head"><div><h3>{{row.name}}</h3><p class="business-secondary">套餐 #{{row.id}}</p></div><el-tag :type="row.enabled?'success':'info'">{{row.enabled?'启用':'停用'}}</el-tag></div>
     <div class="bundle-products"><div v-for="item in row.items" :key="item.productId"><span>{{productName(item.productId)}}</span><span>× {{item.quantity}} {{products.find(p=>p.id===item.productId)?.unit || ''}}</span><span>¥{{formatMoney((products.find(p=>p.id===item.productId)?.price || 0)*item.quantity)}}</span></div></div>
     <div class="bundle-original"><span>当前单买参考合计</span><del>¥{{formatMoney(originalOf(row))}}</del></div>
     <div class="bundle-price">¥{{formatMoney(row.price)}}</div>
     <p v-if="completeBundle(row) && originalOf(row)>Number(row.price)" class="bundle-savings">每套省 ¥{{formatMoney(originalOf(row)-row.price)}} · {{Math.round((originalOf(row)-row.price)/originalOf(row)*100)}}%</p>
     <p v-else class="bundle-warning">{{completeBundle(row)?'当前套餐价不低于单买价，请调整':'包含已下架或已删除的商品，请检查套餐'}}</p>
     <div v-if="rights.manage" class="bundle-card-actions"><el-button link type="primary" @click="editBundle(row)">编辑套餐</el-button><el-button link type="warning" @click="toggleBundle(row)">{{row.enabled?'停用':'启用'}}</el-button><el-button link type="danger" @click="remove('bundles',row)">删除</el-button></div>
    </article>
    <button v-if="rights.manage" class="bundle-create" @click="editBundle()"><span>＋</span><strong>新增固定套餐</strong><p>将经常一起采购的民宿用品组合销售</p></button>
   </div>
   <p class="hint" style="margin-top:20px">单买合计按当前产品参考价计算；套餐不重复享受VIP九五折，库存按所含产品分别扣减。</p>
  </el-tab-pane>
  <el-tab-pane label="客户VIP" name="vip"><el-alert title="开启VIP后，该客户下单自动享受上方固定权益；优惠仍须满足启用状态、有效期和金额门槛。" type="info" :closable="false" show-icon style="margin-bottom:18px"/><el-input v-model="search" placeholder="搜索客户" clearable style="width:300px"/><el-table :data="customers.filter(c=>c.name.includes(search))"><el-table-column prop="name" label="客户"/><el-table-column label="VIP资格"><template #default="{row}"><el-switch :model-value="!!row.vip" :disabled="!rights.manage" :loading="vipLoading===row.id" @change="value=>vip(row,value)"/></template></el-table-column></el-table></el-tab-pane>
 </el-tabs></el-card>
 <el-dialog v-model="visible" title="优惠策略" width="760px"><el-form label-width="105px">
  <el-form-item label="名称"><el-input v-model="form.name" maxlength="100"/></el-form-item>
  <el-form-item label="优惠类型"><el-select v-model="form.type" :disabled="!!form.benefitCode"><el-option v-for="(label,value) in types" :key="value" :label="label" :value="value"/></el-select></el-form-item>
  <el-form-item label="客户范围"><el-select v-model="form.audience" :disabled="!!form.benefitCode"><el-option v-for="(label,value) in audiences" :key="value" :label="label" :value="value"/></el-select></el-form-item>
  <el-form-item v-if="form.audience==='CUSTOMERS'" label="指定客户"><el-select v-model="form.customerIds" multiple filterable style="width:100%"><el-option v-for="c in customers" :key="c.id" :value="c.id" :label="c.name"/></el-select></el-form-item>
  <el-form-item label="适用产品"><el-select v-model="form.productIds" :disabled="!!form.benefitCode" multiple filterable style="width:100%"><el-option v-for="p in products" :key="p.id" :value="p.id" :label="p.name"/></el-select></el-form-item>
  <el-form-item v-if="form.type!=='SPECIAL_PRICE'" label="适用分类"><el-select v-model="form.categories" :disabled="!!form.benefitCode" multiple filterable style="width:100%"><el-option v-for="c in categories" :key="c" :value="c" :label="c"/></el-select></el-form-item>
  <p class="hint">产品和分类均不选表示所有产品；二者同时选择时，任意一个匹配即可。分类仅匹配直接归属该分类的产品。</p>
  <el-form-item v-if="form.type==='DISCOUNT'" label="折扣率"><el-input-number v-model="form.rate" :min="0.0001" :max="1" :precision="4" :step="0.05"/><span>　八五折填写 0.85</span></el-form-item>
  <template v-if="form.type==='FULL_REDUCTION'"><el-form-item label="满多少元"><el-input-number v-model="form.thresholdAmount" :min="0.01" :precision="2"/></el-form-item><el-form-item label="减多少元"><el-input-number v-model="form.reduction" :min="0.01" :precision="2"/></el-form-item><el-form-item label="允许叠加"><el-switch v-model="form.stackable" :disabled="!!form.benefitCode"/><span>　可与套餐、商品优惠叠加</span></el-form-item></template>
  <el-form-item v-if="form.type==='SPECIAL_PRICE'" label="专享单价"><el-input-number v-model="form.specialPrice" :min="0" :precision="2"/><span>　请选择一个适用产品</span></el-form-item>
  <el-form-item label="开始时间"><el-date-picker v-model="form.startsAt" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" placeholder="留空表示不限" format="YYYY-MM-DD HH:mm:ss"/></el-form-item><el-form-item label="结束时间"><el-date-picker v-model="form.endsAt" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" placeholder="留空表示不限" format="YYYY-MM-DD HH:mm:ss"/></el-form-item><el-form-item label="启用"><el-switch v-model="form.enabled"/></el-form-item>
 </el-form><template #footer><el-button @click="visible=false">取消</el-button><el-button type="primary" :loading="busy" @click="savePromotion">保存</el-button></template></el-dialog>
 <el-dialog v-model="bundleVisible" title="固定套餐" width="850px"><el-form label-width="90px"><el-form-item label="套餐名称"><el-input v-model="bundle.name" maxlength="100"/></el-form-item><el-form-item label="套餐价"><el-input-number v-model="bundle.price" :min="0" :precision="2"/></el-form-item><el-form-item label="包含商品"><div><div class="line" v-for="(i,n) in bundle.items" :key="n"><el-select v-model="i.productId" filterable style="width:450px"><el-option v-for="p in products" :key="p.id" :value="p.id" :label="p.name+' / ¥'+p.price"/></el-select><el-input-number v-model="i.quantity" :min="1" :max="1000000"/><el-button link type="danger" @click="bundle.items.splice(n,1)">移除</el-button></div><el-button @click="bundle.items.push({productId:null,quantity:1})">添加商品</el-button></div></el-form-item><el-form-item label="单买合计">¥{{bundleOriginal.toFixed(2)}}</el-form-item><el-form-item label="启用"><el-switch v-model="bundle.enabled"/></el-form-item></el-form><template #footer><el-button @click="bundleVisible=false">取消</el-button><el-button type="primary" :loading="busy" @click="saveBundle">保存</el-button></template></el-dialog>
 </div>
</template>
<script setup>
import {formatDateTime} from '@/utils/date-time'
import {ref,reactive,computed,onMounted} from 'vue'
import {ElMessage,ElMessageBox} from 'element-plus'
import request from '@/utils/request'
import VipBenefits from './components/VipBenefits.vue'
import BusinessHeader from '@/components/BusinessHeader.vue'
const benefitVersion=ref(0),vipLoading=ref(null)
const tab=ref('promotion'),promotions=ref([]),bundles=ref([]),customers=ref([]),products=ref([]),rights=ref({}),search=ref(''),visible=ref(false),bundleVisible=ref(false),busy=ref(false)
const form=reactive({}),bundle=reactive({items:[]}),types={DISCOUNT:'商品折扣',FULL_REDUCTION:'满减',SPECIAL_PRICE:'客户专享价'},audiences={ALL:'全部客户',VIP:'VIP客户',CUSTOMERS:'指定客户'}
const bundleSearch=ref(''),bundleStatus=ref('')
const visibleBundles=computed(()=>bundles.value.filter(b=>(!bundleSearch.value || b.name.includes(bundleSearch.value)) && (!bundleStatus.value || (bundleStatus.value==='enabled')===b.enabled)))
const formatMoney=value=>Number(value||0).toFixed(2)
const originalOf=b=>b.items.reduce((sum,i)=>sum+Number(products.value.find(p=>p.id===i.productId)?.price||0)*i.quantity,0)
const completeBundle=b=>b.items.every(i=>products.value.some(p=>p.id===i.productId))
async function toggleBundle(b){try{await ElMessageBox.confirm((b.enabled?'停用':'启用')+'套餐“'+b.name+'”？','套餐状态')}catch{return}await request.put('/pricing/bundles/'+b.id,{...b,enabled:!b.enabled});ElMessage.success('套餐状态已更新');load()}
const categories=computed(()=>[...new Set(products.value.map(p=>p.category).filter(Boolean))])
const bundleOriginal=computed(()=>bundle.items.reduce((sum,i)=>sum+(Number(products.value.find(p=>p.id===i.productId)?.price)||0)*i.quantity,0))
const productName=id=>products.value.find(p=>p.id===id)?.name||'已删除产品'
const rule=p=>p.type==='DISCOUNT'?p.rate*10+'折':p.type==='FULL_REDUCTION'?'满'+p.thresholdAmount+'减'+p.reduction:'单价 ¥'+p.specialPrice
async function load(){const r=await Promise.all(['/pricing/access','/pricing/promotions','/pricing/bundles','/pricing/customers','/pricing/products'].map(p=>request.get(p)));[rights.value,promotions.value,bundles.value,customers.value,products.value]=r.map(x=>x.data)}
function editPromotion(row){Object.assign(form,{id:null,benefitCode:null,name:'',type:'DISCOUNT',audience:'ALL',customerIds:[],productIds:[],categories:[],rate:0.85,thresholdAmount:2000,reduction:200,specialPrice:0,startsAt:null,endsAt:null,enabled:true,stackable:false},row?JSON.parse(JSON.stringify(row)):{});visible.value=true}
function editBundle(row){Object.assign(bundle,{id:null,name:'',price:0,items:[],enabled:true},row?JSON.parse(JSON.stringify(row)):{});bundleVisible.value=true}
async function savePromotion(){busy.value=true;try{const payload={...form,startsAt:form.startsAt||null,endsAt:form.endsAt||null,categories:form.type==='SPECIAL_PRICE'?[]:form.categories};await request[form.id?'put':'post']('/pricing/promotions'+(form.id?'/'+form.id:''),payload);visible.value=false;ElMessage.success('优惠已保存');benefitVersion.value++;load()}finally{busy.value=false}}
async function saveBundle(){busy.value=true;try{await request[bundle.id?'put':'post']('/pricing/bundles'+(bundle.id?'/'+bundle.id:''),bundle);bundleVisible.value=false;ElMessage.success('套餐已保存');load()}finally{busy.value=false}}
async function remove(type,row){await ElMessageBox.confirm('删除「'+row.name+'」？历史订单优惠记录会保留。','提示');await request.delete('/pricing/'+type+'/'+row.id);ElMessage.success('已删除');load()}
async function vip(c,value){
 try{await ElMessageBox.confirm(value?'开启后，该客户下单自动使用VIP固定折扣和符合门槛的最高一档满减；套餐不重复打折，历史订单不变。确认开启？':'关闭后，新下单不再自动享受VIP权益，历史订单不变。确认关闭？','确认VIP资格')}catch{return}
 vipLoading.value=c.id
 try{await request.put('/pricing/customers/'+c.id+'/vip',{vip:value});c.vip=value?1:0;ElMessage.success('VIP资格已更新')}finally{vipLoading.value=null}
}
onMounted(load)
</script>
<style scoped>.line{display:flex;gap:8px;margin-bottom:12px}.hint{color:#909399;font-size:12px}.bundle-grid{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:20px}.bundle-card{padding:24px;border:1px solid #e4e9f0;border-radius:12px;display:flex;flex-direction:column;background:#fff;box-shadow:0 2px 5px #14273f05}.bundle-card.inactive{background:#fafbfc}.bundle-card-head{display:flex;justify-content:space-between;gap:12px}.bundle-card h3{font-size:17px;line-height:1.5;color:#253246}.bundle-products{margin:24px 0 18px;flex:1}.bundle-products>div{display:grid;grid-template-columns:1fr auto auto;gap:12px;margin:14px 0;color:#7e8a9f;font-size:13px;line-height:1.6}.bundle-original{display:flex;justify-content:space-between;color:#9ba6b5;font-size:13px;border-top:1px dashed #e3e8ef;padding-top:18px}.bundle-price{font-size:28px;font-weight:700;color:#213047;margin-top:18px}.bundle-savings{color:#209b75;font-size:13px;margin-top:8px}.bundle-warning{color:#d58b28;font-size:13px;margin-top:8px}.bundle-card-actions{display:flex;gap:10px;justify-content:flex-end;border-top:1px solid #edf0f5;margin-top:20px;padding-top:14px}.bundle-create{min-height:300px;background:#fbfcfe;border:1px dashed #cbd7e6;border-radius:12px;color:#6e819a;display:flex;flex-direction:column;justify-content:center;align-items:center;gap:14px;cursor:pointer}.bundle-create>span{font-size:32px}.bundle-create p{font-size:12px}.bundle-create:hover{border-color:var(--crm-primary);color:var(--crm-primary)}@media(max-width:1300px){.bundle-grid{grid-template-columns:repeat(2,minmax(0,1fr))}}@media(max-width:850px){.bundle-grid{grid-template-columns:1fr}}
</style>
