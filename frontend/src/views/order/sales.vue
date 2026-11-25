<template>
 <div class="business-page">
  <BusinessHeader title="销售订单" description="查看订单金额、优惠及确认状态；订单确认后占用库存，发货时出库，价格调整和取消操作均保留记录。">
    <el-button @click="load">刷新</el-button><el-button v-if="rights.order" type="primary" @click="edit()">新建订单</el-button>
  </BusinessHeader>
  <div class="business-stat-grid"><div v-for="card in orderSummary" :key="card.label" class="business-stat"><div class="business-stat-label">{{card.label}}</div><div class="business-stat-value">{{card.value}}</div><div class="business-stat-note">{{card.note}}</div></div></div>
  <el-alert :title="'当前数据范围：'+(scopeInfo.order||'正在读取')" type="info" :closable="false" style="margin-bottom:16px"/><el-card shadow="never">
    <BusinessTabs v-model="status" :items="orderTabs" @update:model-value="page=1"/>
    <div class="toolbar">
      <el-input v-model="search" placeholder="搜索订单编号 / 客户" clearable style="width:280px" @input="page=1" />


      <el-select v-model="fulfillment" placeholder="全部履约状态" clearable style="width:160px" @change="page=1"><el-option v-for="v in ['未确认','待发货','部分发货','已发货','已签收','已取消']" :key="v" :label="v" :value="v"/></el-select>
      <el-select v-model="returnStatus" placeholder="全部退货进度" clearable style="width:150px" @change="page=1"><el-option v-for="v in ['无退货','待审核','待收货','待退款','已完成','已驳回']" :key="v" :label="v==='待退款'?'待结算':v" :value="v"/></el-select>
      <el-button @click="search='';status='';fulfillment='';returnStatus='';page=1">重置筛选</el-button><span class="business-filter-count">共 {{filtered.length}} 条订单</span>
    </div>
    <el-table :data="paged" v-loading="loading" stripe>
      <el-table-column label="订单编号" min-width="220"><template #default="{row}"><el-button link type="primary" @click="view(row)">{{row.order_no}}</el-button><p class="business-secondary">{{formatDate(row.order_date || row.created_at)}}</p></template></el-table-column>
      <el-table-column prop="contract_no" label="关联合同" min-width="185"><template #default="{row}">{{row.contract_no || '未关联'}}</template></el-table-column>
      <el-table-column label="客户" min-width="210"><template #default="{row}"><span class="business-primary">{{row.customer_name}}</span></template></el-table-column>
      <el-table-column label="商品原价" width="120"><template #default="{row}">¥{{money(row.original_amount)}}</template></el-table-column>
      <el-table-column label="优惠金额" width="120"><template #default="{row}">¥{{money(row.discount_amount)}}</template></el-table-column>
      <el-table-column label="应付金额" width="120"><template #default="{row}"><strong>¥{{money(row.payable_amount)}}</strong></template></el-table-column>
      <el-table-column label="状态" width="110"><template #default="{row}"><el-tag :type="row.status==='已确认'?'success':row.status==='已取消'?'info':'warning'" effect="light">{{row.status}}</el-tag></template></el-table-column>
      <el-table-column label="退货进度" width="110"><template #default="{row}">{{row.return_status==='待退款'?'待结算':row.return_status}}</template></el-table-column>
      <el-table-column label="已退金额" width="115"><template #default="{row}">¥{{money(row.refunded_amount)}}</template></el-table-column>
      <el-table-column prop="fulfillment_status" label="履约状态" width="120"/>
      <el-table-column label="信用与账期" min-width="260"><template #default="{row}"><el-tag v-if="row.credit_risk?.required" type="danger">需授信例外审批</el-tag><p class="business-secondary">{{row.credit_risk?.message}}</p></template></el-table-column>
      <el-table-column label="操作" width="400" fixed="right"><template #default="{row}">
        <el-button link type="primary" @click="view(row)">详情与记录</el-button>
        <el-button v-if="rights.order && !row.quotation_id && row.status==='草稿'" link type="primary" @click="edit(row)">编辑</el-button>
        <el-button v-if="rights.order && row.credit_risk?.required" link type="warning" @click="applyCredit(row)">授信例外申请</el-button>
        <el-button v-if="rights.order && row.price_approval_required && row.status==='草稿' && !row.approvals?.some(a=>a.type==='订单价格审批' && ['审批中','已通过'].includes(a.status))" link type="warning" @click="submitPriceApproval(row)">价格审批</el-button>
        <el-button v-if="row.approvals?.length" link type="primary" @click="openApproval(row)">审批记录</el-button>
        <el-button v-if="rights.order && row.status==='草稿'" link type="success" :disabled="actionBusy" @click="action(row,'confirm')">确认</el-button>
        <el-button v-if="rights.order && (row.status==='已确认' || rights.manage) && row.status!=='已取消' && !row.return_price_locked" link type="warning" @click="adjust(row)">申请调整价格</el-button>
        <el-button v-if="rights.order && row.status!=='已取消' && ['未确认','待发货'].includes(row.fulfillment_status)" link type="danger" :disabled="actionBusy" @click="action(row,'cancel')">取消</el-button>
      </template></el-table-column>
    </el-table>
    <el-pagination class="pager" v-model:current-page="page" :total="filtered.length" :page-size="10" layout="total, prev, pager, next" background />
  </el-card>

  <el-dialog v-model="visible" :title="form.id?'编辑草稿订单':'新建销售订单'" width="1100px" @closed="closeEditor">
    <el-alert title="草稿会按当前有效规则重新计价；确认后锁定价格并占用库存，后续改价须填写原因。" type="info" :closable="false" show-icon />
    <QuotationOrderSource v-if="visible&&!form.id" :customer-id="form.customerId" @selected="q=>{selectedQuotation=q;if(q)form.customerId=q.customer_id}" @converted="quotationConverted" />
    <div v-show="!selectedQuotation"><CustomerCredit v-if="form.customerId" :customer-id="form.customerId" compact/>
    <el-form label-width="100px" class="order-form">
      <el-form-item label="客户">
        <el-select v-model="form.customerId" :disabled="!!form.id" filterable placeholder="选择客户" style="width:75%" @change="form.promotionIds=[];form.contractId=null;loadContractOptions()">
          <el-option v-for="c in customers" :key="c.id" :value="c.id" :label="c.name" />
        </el-select>
        <el-tag v-if="selectedCustomer" :type="selectedCustomer.vip?'warning':'info'" class="customer-tag">{{selectedCustomer.vip?'VIP客户':'普通客户'}}</el-tag>
      </el-form-item>
      <el-form-item label="订单日期"><el-date-picker v-model="form.orderDate" type="date" value-format="YYYY-MM-DD" placeholder="留空默认当天"  format="YYYY-MM-DD"/></el-form-item>
      <el-form-item label="关联合同">
        <el-select v-model="form.contractId" clearable filterable :loading="contractLoading" :disabled="!form.customerId" placeholder="可选：选择同客户合同" style="width:75%">
          <el-option v-for="c in contractOptions" :key="c.id" :value="c.id" :label="c.no+' · '+c.status" :disabled="c.disabled" />
        </el-select>
        <span class="hint">一笔订单最多关联一份合同，可留空。</span>
      </el-form-item>
      <el-alert v-if="contractError" :title="contractError" type="warning" :closable="false"/>
      <el-form-item label="可用优惠">
        <div v-if="form.customerId" class="customer-summary">当前有 <strong>{{options.filter(o=>o.applicable).length}}</strong> 项优惠可选择，具体门槛和商品范围见“选择优惠”。</div>
        <span v-else class="hint">请先选择客户，系统会查询该客户可用的优惠。</span>
      </el-form-item>
      <VipBenefits v-if="selectedCustomer?.vip"/>
      <el-form-item label="单独购买"><div class="full">
        <div class="line" v-for="(line,i) in form.items" :key="i">
          <el-select v-model="line.productId" filterable placeholder="选择产品" class="product-select"><el-option v-for="p in products" :key="p.id" :value="p.id" :label="p.name+' / ¥'+money(p.price)+' / '+p.unit" /></el-select>
          <el-input-number v-model="line.quantity" :min="1" :max="1000000" />
          <el-button link type="danger" @click="form.items.splice(i,1)">移除</el-button><CustomerPrices v-if="form.customerId&&line.productId" :customer-id="form.customerId" :product-id="line.productId" compact/>
        </div>
        <el-button @click="form.items.push({productId:null,quantity:1})">添加商品</el-button>
      </div></el-form-item>
      <el-form-item label="套餐"><div class="full">
        <div v-for="(line,i) in form.bundles" :key="i" class="line">
          <span class="product-select">{{bundleName(line.bundleId)}}</span><el-input-number v-model="line.quantity" :min="1" :max="1000" /><el-button link type="danger" @click="form.bundles.splice(i,1)">移除</el-button>
        </div>
        <el-button type="primary" plain @click="bundleVisible=true">选择套餐</el-button>
      </div></el-form-item>
      <el-form-item label="优惠策略"><div class="full">
        <el-tag v-for="id in form.promotionIds" :key="id" closable class="selected-tag" @close="togglePromotion(id,false)">{{promotions.find(p=>p.id===id)?.name || '已失效优惠 #'+id}}</el-tag>
        <el-button type="primary" plain :disabled="!form.customerId" @click="promotionVisible=true">选择优惠</el-button>
        <el-button v-if="form.promotionIds.length" link @click="form.promotionIds=[]">清空优惠</el-button>
      </div></el-form-item>
      <template v-if="rights.manage">
        <el-form-item label="人工实付价"><el-input-number v-model="form.manualAmount" :min="0" :precision="2" /><span class="hint">可留空；填写后作为订单最终应付金额</span><el-button v-if="form.manualAmount!==undefined && form.manualAmount!==null" link @click="form.manualAmount=undefined;form.reason=''">取消人工调整</el-button></el-form-item>
        <el-form-item v-if="form.manualAmount!==undefined && form.manualAmount!==null" label="调整原因" required><el-input v-model="form.reason" maxlength="500" show-word-limit placeholder="填写本次价格调整的原因" /></el-form-item>
      </template>
    </el-form>
    <div class="toolbar"><strong>订单价格明细</strong><el-button :loading="pricingLoading" @click="calculate">重新计算</el-button><span class="hint">客户、商品、数量或优惠变化后自动重新计算</span></div>
    <el-alert v-if="quoteError" :title="quoteError" type="warning" :closable="false" show-icon />
    <div v-loading="pricingLoading"><PriceDetails v-if="quote" :value="quote" /><el-empty v-else-if="!quoteError" description="选择客户并添加商品或套餐后显示价格" :image-size="50" /></div>
    </div><template #footer><el-button @click="visible=false">取消</el-button><el-button v-if="!selectedQuotation" type="primary" :disabled="!quote || pricingLoading" :loading="busy" @click="save">保存草稿</el-button></template>
  </el-dialog>

  <el-dialog v-model="promotionVisible" title="选择优惠" width="800px">
    <el-alert title="优惠由后端校验；同一商品的折扣、专享价、套餐互斥，满减按策略决定是否叠加。" :closable="false" type="info" />
    <el-empty v-if="!options.length" description="暂未配置优惠策略，可在“优惠与套餐”中添加" />
    <div v-for="o in options" :key="o.promotion.id" class="option-card">
      <el-checkbox :model-value="form.promotionIds.includes(o.promotion.id)" :disabled="!o.applicable && !form.promotionIds.includes(o.promotion.id)" @change="value=>togglePromotion(o.promotion.id,value)">{{o.promotion.name}}</el-checkbox>
      <p>{{promotionRule(o.promotion)}}</p><p class="hint">适用商品：{{scopeText(o.promotion,products)}}</p>
      <p class="hint">有效期：{{formatDateTime(o.promotion.startsAt,'不限')}} ～ {{formatDateTime(o.promotion.endsAt,'不限')}}</p>
      <el-tag :type="o.applicable?'success':'info'" size="small">{{o.reason}}</el-tag>
    </div>
    <template #footer><el-button type="primary" @click="promotionVisible=false">完成选择</el-button></template>
  </el-dialog>

  <el-dialog v-model="bundleVisible" title="选择套餐" width="900px">
    <el-empty v-if="!bundles.some(b=>b.enabled)" description="暂未配置启用的套餐，可在“优惠与套餐”中添加" />
    <div v-for="b in bundles.filter(x=>x.enabled)" :key="b.id" class="option-card">
      <div class="bundle-heading"><strong>{{b.name}}</strong><el-button type="primary" size="small" :disabled="!bundleAvailable(b)" @click="chooseBundle(b)">加入订单</el-button></div>
      <p>单独购买参考合计 ¥{{money(bundleOriginal(b))}}　套餐价 <strong>¥{{money(b.price)}}</strong>　<el-tag :type="bundleAvailable(b)?'success':'info'">{{bundleAvailable(b)?'每套节省 ¥'+money(bundleOriginal(b)-Number(b.price)):'当前不可用'}}</el-tag></p>
      <p v-for="i in b.items" :key="i.productId" class="hint">{{products.find(p=>p.id===i.productId)?.name || '产品已下架'}} × {{i.quantity}} {{products.find(p=>p.id===i.productId)?.unit}}</p>
      <el-alert v-if="!bundleAvailable(b)" title="套餐商品已下架或套餐价不再低于单买价，请管理员调整后使用。" type="warning" :closable="false" />
    </div>
    <template #footer><el-button type="primary" @click="bundleVisible=false">完成选择</el-button></template>
  </el-dialog>

  <el-dialog v-model="contractLinkVisible" title="关联或变更合同" width="620px" append-to-body>
    <el-alert title="仅变更订单所属合同；清空选择可解除关联，所有变更保留记录。" type="info" :closable="false"/>
    <el-form label-width="90px" style="margin-top:18px"><el-form-item label="合同"><el-select v-model="contractLinkForm.contractId" clearable filterable placeholder="不关联合同" style="width:100%"><el-option v-for="c in linkOptions" :key="c.id" :value="c.id" :label="c.no+' · '+c.status" :disabled="c.disabled"/></el-select></el-form-item><el-form-item label="变更原因" required><el-input v-model="contractLinkForm.reason" type="textarea" maxlength="500" show-word-limit/></el-form-item></el-form>
    <template #footer><el-button @click="contractLinkVisible=false">取消</el-button><el-button type="primary" :loading="contractLinkBusy" @click="saveContractLink">保存关联</el-button></template>
  </el-dialog>
  <el-dialog v-model="detailVisible" title="订单详情" width="1100px">
    <template v-if="detail">
      <p>{{detail.order_no}} · {{detail.customer_name}} <el-tag>{{detail.status}}</el-tag></p>
      <p class="hint">订单日期：{{formatDate(detail.order_date || detail.created_at)}}</p>
      <p class="hint">关联合同：<el-button v-if="detail.contract_id && detail.contract_readable!==false" link type="primary" @click="router.push({path:'/order/contract',query:{contractId:detail.contract_id}})">{{detail.contract_no}}</el-button><span v-else>{{detail.contract_no || '未关联'}}</span></p>
      <el-alert v-if="detail.status==='已确认'" title="此订单价格已锁定。调整价格不会更改商品、数量或库存，并会保留完整记录。" type="info" :closable="false" />
      <p v-if="detail.quotation_id">来源报价单：<el-button link type="primary" @click="router.push({path:'/order/quotations',query:{quotationId:detail.quotation_id}})">{{detail.quotation_no}}</el-button></p><el-tabs v-model="detailTab">
        <el-tab-pane label="产品与优惠明细" name="prices"><PriceDetails :value="normalizedDetail" /></el-tab-pane>
        <el-tab-pane label="信用与账期" name="credit"><el-alert :title="detail.credit_risk?.message||'授信未配置'" :closable="false" type="info"/><p>当前客户欠款 ¥{{money(detail.credit_risk?.exposure)}} · 当前逾期 ¥{{money(detail.credit_risk?.overdue)}} · 可用额度 ¥{{money(detail.credit_risk?.available)}}</p><template v-if="detail.credit_risk?.terms?.payment_mode"><h3>本订单确认时付款约定</h3><p>{{detail.credit_risk.terms.payment_mode==='PREPAID'?'先款后货':(detail.credit_risk.terms.payment_anchor==='RECEIPT'?'全部签收':'订单确认')+'后'+detail.credit_risk.terms.payment_days+'天'}} · 约定收款日期：{{detail.payment_due_date||'待全部签收后起算'}}</p></template><p v-else>本订单未设置授信账期快照，保留原有约定日期：{{formatDate(detail.payment_due_date,'未约定')}}</p></el-tab-pane>
        <el-tab-pane label="发货与物流" name="shipping"><OrderFulfillment :order="detail" :can-ship="rights.ship" @changed="refreshDetail"/></el-tab-pane>
        <el-tab-pane label="回款与应收" name="account" lazy><OrderAccount v-if="detailTab==='account'" :order-id="detail.id" @changed="refreshDetail"/></el-tab-pane>
        <el-tab-pane label="退货与退款" name="returns" lazy><OrderReturns v-if="detailTab==='returns'" :order="detail" @changed="refreshDetail" @open-shipping="detailTab='shipping'"/></el-tab-pane>
        <el-tab-pane label="合同关联记录" name="contract">
          <el-button v-if="rights.order && detail.status!=='已取消' && detail.contract_readable!==false" type="primary" @click="openContractLink">{{detail.contract_id?'变更合同关联':'关联合同'}}</el-button>
          <p class="hint">仅可选择同一客户且有查看权限的合同；变更不会修改金额、库存或回款，需填写原因。</p>
          <el-table :data="detail.contract_events || []" stripe empty-text="尚无合同关联记录"><el-table-column label="变更前" min-width="160"><template #default="{row}">{{row.before_no || '未关联'}}</template></el-table-column><el-table-column label="变更后" min-width="160"><template #default="{row}">{{row.after_no || '未关联'}}</template></el-table-column><el-table-column prop="reason" label="原因" min-width="200"/><el-table-column prop="operator_name" label="操作人" width="110"/><el-table-column prop="created_at" label="时间" min-width="180" :formatter="dateTimeCell"/></el-table>
        </el-tab-pane>
        <el-tab-pane label="订单附件" name="attachments" lazy><BusinessAttachments v-if="detailTab==='attachments'" target-type="ORDER" :target-id="detail.id"/></el-tab-pane>
        <el-tab-pane label="价格调整记录" name="logs">
          <el-table :data="detail.logs"><el-table-column label="时间" width="185"><template #default="{row}">{{formatDateTime(row.created_at)}}</template></el-table-column><el-table-column prop="operator_name" label="操作人" min-width="100" /><el-table-column label="调整前" width="110"><template #default="{row}">{{row.before_amount===null?'—':'¥'+money(row.before_amount)}}</template></el-table-column><el-table-column label="调整后" width="110"><template #default="{row}">¥{{money(row.after_amount)}}</template></el-table-column><el-table-column prop="reason" label="原因 / 操作" min-width="220" /><el-table-column label="历史明细" width="90"><template #default="{row}"><el-button link type="primary" @click="history=parse(row.snapshot)">查看</el-button></template></el-table-column></el-table>
          <template v-if="history"><el-divider>当时的产品与优惠快照</el-divider><PriceDetails :value="history" /></template>
        </el-tab-pane>
      </el-tabs>
      <el-button v-if="rights.order && (detail.status==='已确认' || rights.manage) && detail.status!=='已取消' && !detail.return_price_locked" type="warning" plain @click="adjust(detail)">申请调整价格</el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="adjustVisible" title="调整订单价格" width="1050px">
    <el-alert :title="adjustForm.status==='已确认'?'已确认订单按历史价格计算，调整不会重新扣减库存。请先预览；非管理员提交后须经审批才生效。':'草稿按当前有效优惠重新计算，请填写原因并预览。'" type="info" :closable="false" />
    <el-form label-width="110px" class="order-form"><el-form-item label="当前应付金额">¥{{money(adjustForm.before)}}</el-form-item><el-form-item label="调整后金额" required><el-input-number v-model="adjustForm.amount" :min="0" :precision="2" @change="adjustQuote=null" /></el-form-item><el-form-item label="调整原因" required><el-input v-model="adjustForm.reason" type="textarea" maxlength="500" show-word-limit @input="adjustQuote=null" /></el-form-item></el-form>
    <el-button :loading="busy" @click="previewAdjustment">预览调整结果</el-button>
    <PriceDetails v-if="adjustQuote" :value="adjustQuote" />
    <template #footer><el-button @click="adjustVisible=false">取消</el-button><el-button type="primary" :disabled="!adjustQuote" :loading="busy" @click="saveAdjustment">{{adjustForm.status==='已确认' && !rights.admin?'提交改价审批':'保存价格并记录原因'}}</el-button></template>
  </el-dialog>
 </div>
</template>

<script setup>
import {formatDateTime,formatDate,dateTimeCell} from '@/utils/date-time'
import QuotationOrderSource from '@/components/QuotationOrderSource.vue'
import CustomerPrices from '@/components/CustomerPrices.vue'
import {ref,reactive,computed,onMounted,onBeforeUnmount,watch} from 'vue'
import CustomerCredit from '../customer/CustomerCredit.vue'
import BusinessAttachments from '@/components/BusinessAttachments.vue'
import {ElMessage,ElMessageBox} from 'element-plus'
import request from '@/utils/request'
import {useRoute,useRouter} from 'vue-router'
const route=useRoute(),router=useRouter()
import BusinessHeader from '@/components/BusinessHeader.vue'
import BusinessTabs from '@/components/BusinessTabs.vue'
import PriceDetails from './components/PriceDetails.vue'
import VipBenefits from './components/VipBenefits.vue'
import OrderFulfillment from './components/OrderFulfillment.vue'
import OrderReturns from './components/OrderReturns.vue'
import OrderAccount from './components/OrderAccount.vue'
import {money,promotionRule,scopeText} from './components/pricing-display'
const scopeInfo=ref({})
const orders=ref([]), customers=ref([]), products=ref([]), bundles=ref([]), promotions=ref([]), options=ref([]), rights=ref({})
const fulfillment=ref(''), returnStatus=ref('')
const search=ref(''), status=ref(''), page=ref(1), loading=ref(false), busy=ref(false), actionBusy=ref(false)
const visible=ref(false), quote=ref(null), quoteError=ref(''), pricingLoading=ref(false), promotionVisible=ref(false), bundleVisible=ref(false)
const detailVisible=ref(false), detail=ref(null), detailTab=ref('prices'), history=ref(null), adjustVisible=ref(false), adjustQuote=ref(null)
const selectedQuotation=ref(null)
watch(visible,()=>{selectedQuotation.value=null})
async function quotationConverted(id){visible.value=false;await load();await view({id});ElMessage.success('已按报价生成订单草稿')}
const form=reactive({items:[],bundles:[],promotionIds:[],contractId:null}), adjustForm=reactive({})
let timer, generation=0
const selectedCustomer=computed(()=>customers.value.find(c=>c.id===form.customerId))
const filtered=computed(()=>orders.value.filter(o=>(!search.value || (o.order_no+o.customer_name).includes(search.value)) && (!status.value || o.status===status.value) && (!fulfillment.value || o.fulfillment_status===fulfillment.value) && (!returnStatus.value || o.return_status===returnStatus.value)))
const orderTabs=computed(()=>[{value:'',label:'全部订单',count:orders.value.length},...['草稿','已确认','已取消'].map(value=>({value,label:value,count:orders.value.filter(o=>o.status===value).length}))])
const orderSummary=computed(()=>[{label:'净成交金额（已确认）',value:'¥'+money(orders.value.filter(o=>o.status==='已确认').reduce((sum,o)=>sum+Number(o.net_amount),0)),note:'扣除已验收退货；收退款见账务明细'},...['草稿','已确认','已取消'].map(value=>({label:value+'订单',value:orders.value.filter(o=>o.status===value).length+' 单',note:value==='草稿'?'待确认，尚未扣减库存':value==='已确认'?'价格已锁定，按发货数量出库':'订单已取消，不计入有效金额'}))])
const paged=computed(()=>filtered.value.slice((page.value-1)*10,page.value*10))
const parse=value=>typeof value==='string'?JSON.parse(value):value
const normalizedDetail=computed(()=>({originalAmount:detail.value.original_amount,discountAmount:detail.value.discount_amount,payableAmount:detail.value.payable_amount,discounts:detail.value.discounts,items:detail.value.items.map(i=>({productId:i.product_id,productName:i.product_name,unit:i.unit,quantity:i.quantity,originalPrice:i.original_price,dealPrice:i.deal_price,payableAmount:i.payable_amount,discountAmount:i.discount_amount,bundleName:i.bundle_name}))}))
const bundleName=id=>bundles.value.find(b=>b.id===id)?.name || '套餐已删除 #'+id
const bundleOriginal=b=>b.items.reduce((sum,i)=>sum+Number(products.value.find(p=>p.id===i.productId)?.price || 0)*i.quantity,0)
const bundleAvailable=b=>b.items.every(i=>products.value.some(p=>p.id===i.productId)) && bundleOriginal(b)>Number(b.price)
const contractOptions=ref([]),contractLoading=ref(false),contractError=ref(''),contractLinkVisible=ref(false),contractLinkBusy=ref(false),linkOptions=ref([])
const contractLinkForm=reactive({orderId:null,contractId:null,reason:''})
let contractGeneration=0
async function choices(customerId,current){
  const rows=(await request.get('/sales-orders/contract-options',{params:{customerId}})).data
  if(current?.contract_id && current.contract_readable!==false && !rows.some(c=>c.id===current.contract_id))rows.push({id:current.contract_id,no:current.contract_no,status:current.contract_status,disabled:true})
  return rows
}
async function loadContractOptions(current){
  const seq=++contractGeneration
  contractOptions.value=[];contractError.value=''
  if(!form.customerId)return
  contractLoading.value=true
  try{const rows=await choices(form.customerId,current);if(seq===contractGeneration)contractOptions.value=rows}
  catch{if(seq===contractGeneration)contractError.value='合同选项加载失败，请重新打开订单后重试'}
  finally{if(seq===contractGeneration)contractLoading.value=false}
}
async function openContractLink(){
  const order=detail.value
  linkOptions.value=await choices(order.customer_id,order)
  Object.assign(contractLinkForm,{orderId:order.id,contractId:order.contract_id || null,reason:''})
  contractLinkVisible.value=true
}
async function saveContractLink(){
  if(contractLinkBusy.value)return
  if(!contractLinkForm.reason.trim()){ElMessage.warning('请填写合同关联变更原因');return}
  contractLinkBusy.value=true
  try{await request.put('/sales-orders/'+contractLinkForm.orderId+'/contract',{contractId:contractLinkForm.contractId || null,reason:contractLinkForm.reason});contractLinkVisible.value=false;ElMessage.success('合同关联已保存');await refreshDetail()}
  finally{contractLinkBusy.value=false}
}
function chooseBundle(b){const row=form.bundles.find(i=>i.bundleId===b.id);if(row)row.quantity+=1;else form.bundles.push({bundleId:b.id,quantity:1});ElMessage.success('套餐已加入订单')}
function togglePromotion(id,value){form.promotionIds=value?[...new Set([...form.promotionIds,id])]:form.promotionIds.filter(x=>x!==id)}
async function load(){loading.value=true;try{orders.value=(await request.get('/sales-orders')).data;page.value=Math.min(page.value,Math.max(1,Math.ceil(filtered.value.length/10)))}finally{loading.value=false}}
function closeEditor(){clearTimeout(timer);generation++;quote.value=null;options.value=[];promotionVisible.value=false;bundleVisible.value=false}
async function edit(row){
  const data=row?(await request.get('/sales-orders/'+row.id)).data:null
  const metadata=await Promise.all(['/pricing/customers','/pricing/products','/pricing/bundles','/pricing/promotions'].map(p=>request.get(p)))
  ;[customers.value,products.value,bundles.value,promotions.value]=metadata.map(r=>r.data)
  Object.assign(form,{id:row?.id,customerId:null,contractId:null,orderDate:null,items:[],bundles:[],promotionIds:[],manualAmount:undefined,reason:''},data?.request||{})
  form.orderDate ||= data?.order_date || new Date().toLocaleDateString('sv-SE')
  form.items ||= [];form.bundles ||= [];form.promotionIds ||= []
  if(form.manualAmount===null)form.manualAmount=undefined
  quote.value=null;quoteError.value='';options.value=[];visible.value=true
  await loadContractOptions(data)
}
watch(()=>JSON.stringify([visible.value,form]),()=>{
  clearTimeout(timer);generation++;quote.value=null;quoteError.value=''
  if(visible.value)timer=setTimeout(calculate,400)
  else pricingLoading.value=false
})
async function calculate(){
  clearTimeout(timer)
  const version=++generation
  if(!visible.value || !form.customerId){options.value=[];pricingLoading.value=false;return}
  const payload=JSON.parse(JSON.stringify(form))
  const complete=payload.items.every(i=>i.productId && i.quantity>0) && payload.bundles.every(i=>i.bundleId && i.quantity>0)
  const hasItems=complete && (payload.items.length || payload.bundles.length)
  pricingLoading.value=true
  try{
    const availability=await request.post('/sales-orders/options',complete?payload:{...payload,items:[],bundles:[]},{silent:true})
    if(version!==generation || !visible.value)return
    options.value=availability.data.promotions
    const current=customers.value.find(c=>c.id===payload.customerId)
    if(current)Object.assign(current,availability.data.customer)
    if(hasItems){const result=await request.post('/sales-orders/quote',payload,{silent:true});if(version===generation && visible.value)quote.value=result.data}
  }catch(error){if(version===generation && visible.value)quoteError.value=error.response?.data?.message || error.message}
  finally{if(version===generation)pricingLoading.value=false}
}
async function save(){busy.value=true;try{await request[form.id?'put':'post']('/sales-orders'+(form.id?'/'+form.id:''),form);visible.value=false;ElMessage.success('订单已保存');await load()}finally{busy.value=false}}
async function refreshDetail(){detail.value=(await request.get('/sales-orders/'+detail.value.id)).data;await load()}
async function view(row){detail.value=(await request.get('/sales-orders/'+row.id)).data;history.value=null;detailTab.value='prices';detailVisible.value=true}
async function action(row,type){
  const message=type==='confirm'?`${rights.value.admin&&row.price_approval_required?'此单为特殊价格，管理员确认将作为特别处理留痕。':''}确认订单并按 ¥${money(row.payable_amount)} 锁定价格、占用库存？`:'取消订单？尚未发货的占用库存会释放；已发货订单不能直接取消。'
  try{await ElMessageBox.confirm(message,'确认操作')}catch{return}
  actionBusy.value=true
  try{await request.post('/sales-orders/'+row.id+'/'+type);ElMessage.success('操作成功');await load()}finally{actionBusy.value=false}
}
function adjust(row){Object.assign(adjustForm,{id:row.id,before:row.payable_amount,status:row.status,amount:Number(row.payable_amount),reason:''});adjustQuote.value=null;adjustVisible.value=true}
async function previewAdjustment(){busy.value=true;try{adjustQuote.value=(await request.post('/sales-orders/'+adjustForm.id+(adjustForm.status==='已确认'&&!rights.value.admin?'/approval-preview':'/adjust/preview'),adjustForm)).data}finally{busy.value=false}}
async function submitPriceApproval(row){
  try{const {value}=await ElMessageBox.prompt('请说明特殊价格依据，按已保存的订单快照提交审批。','订单价格审批',{inputType:'textarea',inputValidator:v=>!!v?.trim()&&v.length<=500||'请填写500字以内的原因'});const r=await request.post('/approvals/price',{orderId:row.id,amount:row.payable_amount,reason:value});ElMessage.success('申请已提交');await load();router.push({path:'/approval',query:{approvalId:r.data.id}})}catch(e){if(e==='cancel'||e==='close')return}
}
function openApproval(row){const last=row.approvals?.[0];if(last)router.push({path:'/approval',query:{approvalId:last.id}})}
async function saveAdjustment(){
  const approval=adjustForm.status==='已确认'&&!rights.value.admin
  try{await ElMessageBox.confirm(approval?`申请将金额从 ¥${money(adjustForm.before)} 调整为 ¥${money(adjustQuote.value.payableAmount)}？审批通过前维持原价。`:`确认保存 ¥${money(adjustQuote.value.payableAmount)} 的价格并记录本次原因？`,'确认价格变更')}catch{return}
  busy.value=true
  try{if(approval){const r=await request.post('/approvals/price',{orderId:adjustForm.id,amount:adjustForm.amount,reason:adjustForm.reason});adjustVisible.value=false;ElMessage.success('改价申请已提交，审批通过后生效');await load();router.push({path:'/approval',query:{approvalId:r.data.id}})}else{const result=await request.post('/sales-orders/'+adjustForm.id+'/adjust',adjustForm);adjustVisible.value=false;ElMessage.success('价格调整已记录，特殊草稿价格须审批后确认');if(detailVisible.value&&detail.value.id===adjustForm.id){detail.value=result.data;history.value=null}await load()}}finally{busy.value=false}
}
async function applyCredit(row){let value;try{({value}=await ElMessageBox.prompt('请说明超额度或逾期情况下继续赊销的理由；经理、总监通过后仍需重新确认订单。','授信例外申请',{inputType:'textarea',inputValidator:v=>!!v?.trim()&&v.length<=700||'请填写700字以内原因'}))}catch{return}const result=await request.post('/credit/orders/'+row.id+'/apply',{reason:value});ElMessage.success('授信例外已提交，两级通过后可确认订单');await load();router.push({path:'/approval',query:{approvalId:result.data.id}})}
async function openTask(){const id=String(route.query.orderId||'');if(!/^[1-9][0-9]*$/.test(id)){detailVisible.value=false;return;}const tab=String(route.query.tab||'prices');try{await view({id});detailTab.value=['prices','shipping','account','returns','logs','credit','attachments','contract'].includes(tab)?tab:'prices'}catch{detailVisible.value=false}}
watch(()=>[route.query.orderId,route.query.tab,route.query.returnId],openTask)
async function openNew(){if(route.query.action!=='new' || !rights.value.order)return;await edit();const query={...route.query};delete query.action;await router.replace({query})}
watch(()=>route.query.action,openNew)
onMounted(async()=>{scopeInfo.value=(await request.get('/data-scope')).data;rights.value=(await request.get('/pricing/access')).data;await load();await openTask();await openNew()})
onBeforeUnmount(()=>{clearTimeout(timer);generation++})
</script>
<style scoped>
.toolbar,.line{display:flex;gap:12px;margin-bottom:14px;align-items:center}.line{flex-wrap:wrap}.full{width:100%}.product-select{width:560px;max-width:100%}
.order-form{margin-top:20px}.hint{color:#909399;font-size:12px;margin-left:8px}.customer-tag,.selected-tag{margin-left:12px}.selected-tag{margin:0 10px 8px 0}
.customer-summary{color:#606266}.option-card{padding:16px;border:1px solid #ebeef5;border-radius:6px;margin-top:14px}.option-card p{margin:10px 0;line-height:1.6}.bundle-heading{display:flex;justify-content:space-between;align-items:center}.pager{margin-top:20px;justify-content:flex-end}
</style>
