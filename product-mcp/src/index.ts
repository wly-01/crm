import express from 'express';
import { timingSafeEqual } from 'node:crypto';
import { StreamableHTTPServerTransport } from '@modelcontextprotocol/sdk/server/streamableHttp.js';
import { CrmClient } from './client.js';
import { createServer } from './server.js';

const key=process.env.MCP_API_KEY || '';
if(key.length<32) throw new Error('请设置至少32字符的 MCP_API_KEY');
const port=Number(process.env.MCP_PORT || 3100);
if(!Number.isInteger(port)||port<1||port>65535) throw new Error('MCP_PORT 无效');
const client=new CrmClient(process.env.CRM_API_BASE_URL || 'http://127.0.0.1:8080/api',process.env.CRM_API_TOKEN || '');
const app=express();
app.disable('x-powered-by');
app.get('/health',(_req,res)=>res.json({status:'ok',service:'muan-product-mcp',crmConfigured:!!process.env.CRM_API_TOKEN,writes:process.env.MCP_ENABLE_WRITES==='true'}));
app.use('/mcp',(req,res,next)=>{
  // 本机绑定 + Host/Origin 校验，防止 DNS rebinding 和跨站调用。
  if(!['127.0.0.1','localhost','[::1]'].includes(req.hostname)) {res.sendStatus(403);return;}
  const origin=req.headers.origin;
  if(origin && ![`http://127.0.0.1:${port}`,`http://localhost:${port}`].includes(origin)) {res.sendStatus(403);return;}
  const supplied=Buffer.from(req.headers.authorization || ''); const expected=Buffer.from('Bearer '+key);
  if(supplied.length!==expected.length||!timingSafeEqual(supplied,expected)){res.sendStatus(401);return;}
  next();
});
app.use(express.json({limit:'256kb'}));
async function handleMcp(req:express.Request,res:express.Response,crm:CrmClient,writes:boolean){
  const server=createServer(crm,writes);
  const transport=new StreamableHTTPServerTransport({sessionIdGenerator:undefined,enableJsonResponse:true});
  res.on('close',()=>{void transport.close();void server.close();});
  try {await server.connect(transport);await transport.handleRequest(req,res,req.body);}
  catch {if(!res.headersSent)res.status(500).json({error:'MCP 请求失败'});}
}
app.post('/mcp',(req,res)=>handleMcp(req,res,client,process.env.MCP_ENABLE_WRITES==='true'));
app.post('/agent-mcp',(req,res)=>{
  const key=process.env.MCP_AGENT_KEY || '';
  const a=Buffer.from(req.headers.authorization || ''),b=Buffer.from('Bearer '+key);
  if(key.length<32||a.length!==b.length||!timingSafeEqual(a,b)){res.sendStatus(401);return;}
  if(!['127.0.0.1','localhost','[::1]'].includes(req.hostname)||req.headers.origin){res.sendStatus(403);return;}
  const token=req.headers['x-crm-token'];
  if(typeof token!=='string'||!token||token.length>8192){res.sendStatus(401);return;}
  return handleMcp(req,res,new CrmClient(process.env.CRM_API_BASE_URL || 'http://127.0.0.1:8080/api',token),false);
});
app.all('/mcp',(_req,res)=>res.status(405).set('Allow','POST').end());
const listener=app.listen(port,'127.0.0.1',()=>console.error(`Product MCP: http://127.0.0.1:${port}/mcp`));
for(const signal of ['SIGINT','SIGTERM'])process.on(signal,()=>{listener.close(()=>process.exit(0));listener.closeIdleConnections();});
