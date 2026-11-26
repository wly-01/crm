import {test} from 'node:test';
import assert from 'node:assert/strict';
import http from 'node:http';
import {spawn} from 'node:child_process';
import {Client} from '@modelcontextprotocol/sdk/client/index.js';
import {StreamableHTTPClientTransport} from '@modelcontextprotocol/sdk/client/streamableHttp.js';
const key='quotation-test-key-12345678901234567890';
async function listen(s){await new Promise(r=>s.listen(0,'127.0.0.1',r));return s.address().port;}
test('quotation MCP exposes preview preparation but no confirm/approval/convert tool',async()=>{
 const seen=[];const api=http.createServer(async(req,res)=>{
  let raw='';for await(const part of req)raw+=part;seen.push({url:req.url,auth:req.headers.authorization,body:raw?JSON.parse(raw):null});res.setHeader('Content-Type','application/json');
  if(raw&&JSON.parse(raw).reason==='reject'){res.writeHead(400).end(JSON.stringify({message:'报价有效期已过期'}));return;}
  const item={productId:8,productName:'浴巾',quantity:10,dealPrice:20,payableAmount:200};
  const proposal={id:12,status:'pending',version:1,request:{name:'建议',validUntil:'2030-01-01'},preview:{amount:200,warnings:[],snapshot:{quote:{items:[item]}}}};
  let data=req.method==='POST'?proposal:req.url.includes('/quotations/99')?{snapshot:{quote:{items:[item]},products:[{id:8}]},currentInventory:[{productId:8}],revision:1}:req.url.includes('/quote-proposals')?{items:[proposal],total:1}:{items:[{id:99,name:'历史报价'}],total:1};
  res.end(JSON.stringify({code:200,data}));
 });const apiPort=await listen(api);const reserve=http.createServer();const port=await listen(reserve);await new Promise(r=>reserve.close(r));
 const proc=spawn(process.execPath,['dist/index.js'],{env:{...process.env,QUOTATION_MCP_PORT:String(port),QUOTATION_MCP_KEY:key,CRM_API_BASE_URL:`http://127.0.0.1:${apiPort}/api`},stdio:'ignore',windowsHide:true});
 const base=`http://127.0.0.1:${port}`;const clients=[];
 try{
  let ready=false;for(let i=0;i<100;i++){try{ready=(await fetch(base+'/health')).ok;}catch{}if(ready)break;await new Promise(r=>setTimeout(r,50));}assert.ok(ready);
  for(const run of [undefined,'run-12345678']){
   const c=new Client({name:'test',version:'1'});clients.push(c);await c.connect(new StreamableHTTPClientTransport(new URL(base+'/mcp'),{requestInit:{headers:{Authorization:'Bearer '+key,'X-CRM-Token':'user-a','X-CRM-Session':'31',...(run?{'X-CRM-Run':run}:{})}}}));
   const tools=(await c.listTools()).tools;assert.equal(tools.length,4);assert.ok(!tools.some(t=>/confirm|approve|convert|submit/.test(t.name)));assert.equal(tools.find(t=>t.name==='prepare_quotation_proposal').annotations.readOnlyHint,false);
   await c.callTool({name:'list_customer_quotations',arguments:{}});assert.equal(seen.at(-1).url,'/api/assistant/sessions/31/quotations?page=1&pageSize=10');
   const detail=await c.callTool({name:'get_customer_quotation',arguments:{quotationId:99,revision:1}});assert.equal(JSON.parse(detail.content[0].text).itemTotal,1);
   const args={name:'建议',validUntil:'2030-01-01',items:[{productId:8,quantity:10,unitPrice:20}]};const before=seen.length;
   const result=await c.callTool({name:'prepare_quotation_proposal',arguments:{...args,runKey:'forged-run'}});
   if(!run){assert.equal(result.isError,true);assert.equal(seen.length,before);}else{
    assert.equal(seen.at(-1).body.runKey,run);assert.equal(seen.at(-1).url,'/api/assistant/sessions/31/quote-proposals');assert.equal(JSON.parse(result.content[0].text).status,'pending');
    const invalid=await c.callTool({name:'prepare_quotation_proposal',arguments:{...args,reason:'reject'}});assert.equal(invalid.isError,true);assert.ok(invalid.content[0].text.includes('报价有效期已过期'));
   }
  }
 }finally{for(const c of clients)await c.close();proc.kill();await new Promise(r=>api.close(r));}
});
