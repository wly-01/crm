import express from 'express';
import {timingSafeEqual} from 'node:crypto';
import {StreamableHTTPServerTransport} from '@modelcontextprotocol/sdk/server/streamableHttp.js';
import {CrmClient} from './client.js';
import {createServer} from './server.js';

const key=process.env.AFTER_SALES_MCP_KEY || '';
if(key.length<32)throw new Error('配置至少32字符的 AFTER_SALES_MCP_KEY');
const port=Number(process.env.AFTER_SALES_MCP_PORT||3105);
if(!Number.isInteger(port)||port<1||port>65535)throw new Error('AFTER_SALES_MCP_PORT 无效');
const app=express();app.disable('x-powered-by');
app.get('/health',(_req,res)=>res.json({status:'ok',service:'muan-after-sales-mcp',writes:false}));
app.use('/mcp',(req,res,next)=>{
 if(!['127.0.0.1','localhost','[::1]'].includes(req.hostname)||req.headers.origin){res.sendStatus(403);return;}
 const a=Buffer.from(req.headers.authorization||''),b=Buffer.from('Bearer '+key);
 if(a.length!==b.length||!timingSafeEqual(a,b)){res.sendStatus(401);return;}
 const token=req.headers['x-crm-token'],session=req.headers['x-crm-session'];
 if(typeof token!=='string'||!token||token.length>8192||typeof session!=='string'||!/^\d{1,15}$/.test(session)||Number(session)<1){res.sendStatus(401);return;}
 next();
});
app.use(express.json({limit:'128kb'}));
app.post('/mcp',async(req,res)=>{
 const crm=new CrmClient(process.env.CRM_API_BASE_URL||'http://127.0.0.1:8080/api',req.headers['x-crm-token'] as string);
 const server=await createServer(crm,req.headers['x-crm-session'] as string);
 const transport=new StreamableHTTPServerTransport({sessionIdGenerator:undefined,enableJsonResponse:true});
 res.on('close',()=>{void transport.close();void server.close();});
 try{await server.connect(transport);await transport.handleRequest(req,res,req.body);}catch{if(!res.headersSent)res.status(500).json({error:'MCP 请求失败'});}
});
app.all('/mcp',(_req,res)=>res.status(405).set('Allow','POST').end());
const listener=app.listen(port,'127.0.0.1',()=>console.error(`Order MCP: http://127.0.0.1:${port}/mcp`));
for(const signal of ['SIGINT','SIGTERM'])process.on(signal,()=>{listener.close(()=>process.exit(0));listener.closeIdleConnections();});
