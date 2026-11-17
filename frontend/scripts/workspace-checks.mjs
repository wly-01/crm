import assert from 'node:assert/strict'
import { createActions, quarterGoal } from '../src/utils/workspace-actions.js'
import { buildNavigation } from '../src/utils/navigation.js'

const user = role => ({roleCodes:[role],permissions:['clue','customer','order']})
for(const role of ['ROLE_SALESPERSON','ROLE_SALES_MANAGER','ROLE_SALES_DIRECTOR']) {
  assert.deepEqual(createActions(user(role)).map(a=>a.label),['新增客户','新建订单'])
}
assert.equal(createActions(user('ROLE_OPERATOR')).length,3)
assert.equal(createActions(user('ROLE_FINANCE')).length,0)
assert.equal(createActions({...user('ROLE_OPERATOR'),handoverOnly:true}).length,0)
assert.equal(createActions({...user('ROLE_SALESPERSON'),permissions:[]}).length,0)
const result=quarterGoal({today:'2026-11-17',targets:[
  {period:'季度',start_date:'2026-10-01',end_date:'2026-12-31',amount:'100',actual:'110'},
  {period:'月度',start_date:'2026-11-01',end_date:'2026-11-30',amount:'999',actual:'999'},
  {period:'季度',start_date:'2026-07-01',end_date:'2026-09-30',amount:'999',actual:'999'}
]})
assert.equal(result.title,'2026 Q4 业绩目标')
assert.equal(result.target,100)
assert.ok(Math.abs(result.percent-110)<0.0001)
assert.equal(quarterGoal({today:'2026-11-17',targets:[]}).percent,null)
assert.equal(result.basis,'季度目标')
const monthlyGoal=quarterGoal({today:'2026-11-17',targets:[
  {period:'月度',start_date:'2026-10-01',amount:'100',actual:'80'},
  {period:'月度',start_date:'2026-11-01',amount:'200',actual:'100'},
  {period:'月度',start_date:'2026-12-01',amount:'300',actual:'0'},
  {period:'月度',start_date:'2026-09-01',amount:'999',actual:'999'},
  {period:'月度',start_date:'2027-01-01',amount:'999',actual:'999'},
  {period:'年度',start_date:'2026-01-01',amount:'999',actual:'999'}
]})
assert.equal(monthlyGoal.target,600)
assert.equal(monthlyGoal.actual,180)
assert.equal(monthlyGoal.percent,30)
assert.match(monthlyGoal.basis,/月度目标汇总/)
assert.equal(quarterGoal({today:'2027-01-15',targets:[
  {period:'月度',start_date:'2026-12-01',amount:999,actual:999},
  {period:'月度',start_date:'2027-01-01',amount:100,actual:10}
]}).target,100)
const routes=[{path:'approval',component:()=>{},meta:{permission:'approval',menuCode:'approval:list'}}]
const tree=[{id:1,code:'approval',name:'审批',status:1,type:1,children:[{id:2,code:'approval:list',name:'审批管理',status:1,type:2}]}]
assert.equal(buildNavigation(tree,routes,{permissions:['approval']})[0].children[0].fullPath,'/approval')
assert.deepEqual(buildNavigation(tree,routes,{permissions:[]}),[])
console.log('工作区验收通过：角色新建入口、真实季度目标、审批菜单映射及无权限菜单隐藏。')
