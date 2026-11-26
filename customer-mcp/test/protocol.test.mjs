import {test} from 'node:test';
import assert from 'node:assert/strict';
import http from 'node:http';
import {spawn} from 'node:child_process';
import {Client} from '@modelcontextprotocol/sdk/client/index.js';
import {StreamableHTTPClientTransport} from '@modelcontextprotocol/sdk/client/streamableHttp.js';
const key='customer-mcp-test-key-12345678901234567890';
async function listen(s){await new Promise(r=>s.listen(0,'127.0.0.1',r));return s.address().port;}
test('customer MCP binds every tool to its session, isolates users, omits personal contact fields',async()=>{
 const seen=[];const api=http.createServer((req,res)=>{
  seen.push({url:req.url,auth:req.headers.authorization});res.setHeader('Content-Type','application/json');
  if(req.headers.authorization==='Bearer denied'){res.writeHead(403).end('{}');return;}
  const data=req.url.includes('customer-context')?{customer:{id:8,name:'栖山民宿',phone:'private-phone',remark:'private-note'},contacts:[{email:'private-email'}],canReadPrices:true}:{items:[{content:'沟通记录',deal_price:20}],total:1};
  res.end(JSON.stringify({code:200,data}));
 });const apiPort=await listen(api);const reserve=http.createServer();const port=await listen(reserve);await new Promise(r=>reserve.close(r));
 const proc=spawn(process.execPath,['dist/index.js'],{env:{...process.env,CUSTOMER_MCP_PORT:String(port),CUSTOMER_MCP_KEY:key,CRM_API_BASE_URL:`http://127.0.0.1:${apiPort}/api`},stdio:'ignore',windowsHide:true});
 const url=`http://127.0.0.1:${port}`;const clients=[];
 try{
  let ok=false;for(let i=0;i<100;i++){try{ok=(await fetch(url+'/health')).ok;}catch{}if(ok)break;await new Promise(r=>setTimeout(r,50));}assert.ok(ok);
  assert.equal((await fetch(url+'/mcp',{method:'POST'})).status,401);
  assert.equal((await fetch(url+'/mcp',{method:'POST',headers:{Authorization:'Bearer '+key,'X-CRM-Token':'u','X-CRM-Session':'../../1'}})).status,401);
  for(const [token,sid] of [['user-a','12'],['user-b','13'],['denied','14']]){
   const c=new Client({name:'test',version:'1'});clients.push(c);await c.connect(new StreamableHTTPClientTransport(new URL(url+'/mcp'),{requestInit:{headers:{Authorization:'Bearer '+key,'X-CRM-Token':token,'X-CRM-Session':sid}}}));
   const tools=await c.listTools();assert.equal(tools.tools.length,3);assert.ok(tools.tools.every(t=>t.annotations.readOnlyHint));
   const result=await c.callTool({name:'get_linked_customer',arguments:{customerId:999}});
   assert.equal(seen.at(-1).url,`/api/assistant/sessions/${sid}/customer-context`);assert.equal(seen.at(-1).auth,'Bearer '+token);
   if(token==='denied'){assert.equal(result.isError,true);continue;}
   assert.ok(!JSON.stringify(result).includes('private-'));
   await c.callTool({name:'list_customer_follows',arguments:{page:2,pageSize:5}});assert.equal(seen.at(-1).url,`/api/assistant/sessions/${sid}/customer-follows?page=2&pageSize=5`);
   await c.callTool({name:'list_customer_prices',arguments:{}});assert.equal(seen.at(-1).url,`/api/assistant/sessions/${sid}/customer-prices?page=1&pageSize=10`);
   const count=seen.length;assert.equal((await c.callTool({name:'list_customer_follows',arguments:{page:0}})).isError,true);assert.equal(seen.length,count);
  }
 }finally{for(const c of clients)await c.close();proc.kill();await new Promise(r=>api.close(r));}
});
