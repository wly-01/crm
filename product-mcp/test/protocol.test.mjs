import { test } from 'node:test';
import assert from 'node:assert/strict';
import http from 'node:http';
import { spawn } from 'node:child_process';
import { Client } from '@modelcontextprotocol/sdk/client/index.js';
import { StreamableHTTPClientTransport } from '@modelcontextprotocol/sdk/client/streamableHttp.js';

const agentKey='agent-only-key-12345678901234567890123';
const key='test-only-key-123456789012345678901234';
const product={id:1,name:'毛巾',price:20,category:'布草',unit:'条',status:'在售',stock:12,reservedStock:2,attributes:{},packings:[]};
async function listen(server) {await new Promise(r=>server.listen(0,'127.0.0.1',r));return server.address().port;}
for(const writes of [false,true]) test(`MCP HTTP protocol and tools (writes=${writes})`,async()=>{
 const requests=[];
 const mock=http.createServer(async(req,res)=>{
  let body='';for await(const chunk of req)body+=chunk;
  requests.push({auth:req.headers.authorization,url:req.url,method:req.method,body:body?JSON.parse(body):null});
  if(!['Bearer fake-crm-token','Bearer user-a','Bearer user-b'].includes(req.headers.authorization)){res.writeHead(401).end();return;}
  let data=req.url.startsWith('/api/products?')?[product]:req.url==='/api/product-categories'?[{name:'布草'}]:req.url==='/api/product-units'?[{name:'条'}]:product;
  if(req.method!=='GET')data={...product,...JSON.parse(body)};
  res.setHeader('Content-Type','application/json');res.end(JSON.stringify({code:200,data}));
 });
 const backendPort=await listen(mock);
 const reserve=http.createServer();const port=await listen(reserve);await new Promise(r=>reserve.close(r));
 const child=spawn(process.execPath,['dist/index.js'],{env:{...process.env,MCP_PORT:String(port),MCP_API_KEY:key,MCP_AGENT_KEY:agentKey,CRM_API_TOKEN:'fake-crm-token',CRM_API_BASE_URL:`http://127.0.0.1:${backendPort}/api`,MCP_ENABLE_WRITES:String(writes)},stdio:'ignore',windowsHide:true});
 const base=`http://127.0.0.1:${port}`;
 const client=new Client({name:'integration-test',version:'1.0.0'});
 try {
  let ready=false;for(let i=0;i<100;i++){try{ready=(await fetch(base+'/health')).ok;}catch{}if(ready)break;await new Promise(r=>setTimeout(r,50));}assert.ok(ready);
  assert.equal((await fetch(base+'/mcp',{method:'POST',headers:{'Content-Type':'application/json'},body:'{}'})).status,401);
  assert.equal((await fetch(base+'/mcp',{method:'POST',headers:{Authorization:'Bearer '+key,Origin:'https://untrusted.example','Content-Type':'application/json'},body:'{}'})).status,403);
  await client.connect(new StreamableHTTPClientTransport(new URL(base+'/mcp'),{requestInit:{headers:{Authorization:'Bearer '+key}}}));
  for(const token of ['user-a','user-b']){
   const c=new Client({name:'identity-test',version:'1.0.0'});
   try{await c.connect(new StreamableHTTPClientTransport(new URL(base+'/agent-mcp'),{requestInit:{headers:{Authorization:'Bearer '+agentKey,'X-CRM-Token':token}}}));
    assert.equal((await c.listTools()).tools.length,5);
    await c.callTool({name:'get_product',arguments:{id:1}});
    assert.equal(requests.at(-1).auth,'Bearer '+token);
   }finally{await c.close();}
  }
  assert.equal((await fetch(base+'/agent-mcp',{method:'POST',headers:{Authorization:'Bearer '+key,'Content-Type':'application/json'},body:'{}'})).status,401);
  assert.equal((await fetch(base+'/agent-mcp',{method:'POST',headers:{Authorization:'Bearer '+agentKey,'Content-Type':'application/json'},body:'{}'})).status,401);
  const tools=await client.listTools();assert.equal(tools.tools.length,writes?8:5);
  const call=(name,args={})=>client.callTool({name,arguments:args});
  const parse=r=>JSON.parse(r.content[0].text);
  assert.equal(parse(await call('list_products',{page:1,pageSize:1})).total,1);
  assert.equal(parse(await call('get_product',{id:1})).name,'毛巾');
  assert.equal(parse(await call('get_product_inventory',{id:1})).availableStock,10);
  assert.equal(parse(await call('list_product_categories'))[0].name,'布草');
  assert.equal(parse(await call('list_product_units'))[0].name,'条');
  assert.equal((await call('get_product',{id:-1})).isError,true);
  if(writes){
   const count=requests.length;
   assert.equal((await call('create_product',{product:{name:'浴巾',price:30},confirmed:false})).isError,true);
   assert.equal(requests.length,count);
   await call('create_product',{product:{name:'浴巾',price:30},confirmed:true});assert.equal(requests.at(-1).body.stock,0);
   await call('update_product',{id:1,product:{name:'浴巾',price:35},confirmed:true});assert.equal(requests.at(-1).body.stock,null);
   await call('set_product_status',{id:1,status:'下架',confirmed:true});assert.equal(requests.at(-1).body.price,20);assert.equal(requests.at(-1).body.status,'下架');assert.equal(requests.at(-1).body.stock,null);
  }
 }finally{await client.close();child.kill();await new Promise(r=>mock.close(r));}
});
