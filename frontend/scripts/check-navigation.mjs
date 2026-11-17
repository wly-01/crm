import assert from 'node:assert/strict'
import {buildNavigation} from '../src/utils/navigation.js'
const admin={roleCodes:['ROLE_ADMIN']}
const child=(id,status=1)=>({id,code:'dashboard:'+id,name:String(id),type:2,status,sortOrder:id,children:[]})
const root={id:1,code:'dashboard',name:'工作台',type:1,status:1,sortOrder:0,children:[child(3),child(2),child(4,0),{...child(5),type:3}]}
let menus=buildNavigation([root],[],admin)
assert.deepEqual(menus[0].children.map(x=>x.id),[2,3])
assert.equal(menus[0].children[0].fullPath,'/menu/2')
assert.equal(buildNavigation([{...root,status:0}],[],admin).length,0)
assert.equal(buildNavigation([root],[],{permissions:[]}).length,0)
assert.equal(buildNavigation([root],[],{permissions:['dashboard']})[0].children.length,2)
const routes=[{path:'dashboard',meta:{permission:'dashboard'},children:[{path:'overview',component:{},meta:{menuCode:'dashboard:2'}}]}]
assert.equal(buildNavigation([root],routes,admin)[0].children[0].fullPath,'/dashboard/overview')
root.children[0].status=0
assert.equal(buildNavigation([root],[],admin)[0].children.length,1)
console.log('Passed: enable/disable, parent disable, ordering, button exclusion, role visibility, route mapping and fallback')
