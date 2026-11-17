import assert from 'node:assert/strict'
import {returnAvailability as reason} from '../src/views/order/components/return-availability.js'
const order={status:'已确认'},data={rights:{apply:true},pending:false,options:[{shipped_quantity:0,claimed_quantity:0}]}
assert.match(reason(order,data),/尚未登记发货/)
assert.match(reason(order,{...data,pending:true}),/已有进行中/)
assert.match(reason(order,{...data,rights:{apply:false}}),/没有申请退货权限/)
assert.match(reason({status:'草稿'},data),/只有已确认/)
assert.match(reason(order,{...data,options:[{shipped_quantity:10,claimed_quantity:10}]}),/暂无可退数量/)
assert.equal(reason(order,{...data,options:[{shipped_quantity:10,claimed_quantity:3}]}),'')
assert.match(reason(order,data,true),/正在读取/)
assert.match(reason(order,data,false,'网络失败'),/读取失败/)
console.log('Passed: return eligibility, pending, ownership role, draft, exhausted quantities and load failure messages')
