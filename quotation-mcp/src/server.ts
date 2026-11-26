import {McpServer} from '@modelcontextprotocol/sdk/server/mcp.js';
import {z} from 'zod';
import {CrmClient} from './client.js';

export function createServer(client:CrmClient,sessionId:string,runKey?:string){
 const server=new McpServer({name:'muan-quotation-mcp',version:'1.0.0'});
 const base='/assistant/sessions/'+sessionId;
 const tool=(name:string,description:string,schema:any,call:(a:any)=>Promise<any>,prepare=false)=>{
  server.registerTool(name,{description,inputSchema:schema,annotations:{readOnlyHint:!prepare,destructiveHint:false,openWorldHint:true}},async(args:any)=>{
   try{return {content:[{type:'text' as const,text:JSON.stringify(await call(args))}]};}
   catch(e){return {isError:true,content:[{type:'text' as const,text:e instanceof Error?e.message:'报价工具执行失败'}]};}
  });
 };
 const number=z.number().int().min(1).max(Number.MAX_SAFE_INTEGER);
 const page={page:z.number().int().min(1).max(100000).default(1),pageSize:z.number().int().min(1).max(30).default(10)};
 tool('list_customer_quotations','分页查询本会话客户的正式历史报价，包含版本、有效期与审批状态。',page,a=>client.request(base+`/quotations?page=${a.page}&pageSize=${a.pageSize}`));
 tool('get_customer_quotation','分页读取某份报价及指定版本商品。历史价格快照与当前库存分开返回。',{quotationId:number,revision:z.number().int().positive().optional(),itemPage:z.number().int().min(1).max(1000).default(1),itemPageSize:z.number().int().min(1).max(20).default(10)},async a=>{
  const q=await client.request(base+`/quotations/${a.quotationId}`+(a.revision?`?revision=${a.revision}`:''));
  const all=q.snapshot.quote.items,items=all.slice((a.itemPage-1)*a.itemPageSize,a.itemPage*a.itemPageSize),ids=new Set(items.map((i:any)=>Number(i.productId)));
  return {...q,snapshot:{...q.snapshot,quote:{...q.snapshot.quote,items},products:q.snapshot.products.filter((p:any)=>ids.has(Number(p.id)))},currentInventory:q.currentInventory.filter((p:any)=>ids.has(Number(p.productId))),itemTotal:all.length,itemPage:a.itemPage,itemPageSize:a.itemPageSize};
 });
 tool('list_quotation_proposals','查询本会话AI建议预览摘要；pending不是正式报价，完整明细在页面核对。',page,async a=>{
  const page=await client.request(base+`/quote-proposals?page=${a.page}&pageSize=${a.pageSize}`);
  return {...page,items:page.items.map((r:any)=>({id:r.id,status:r.status,version:r.version,name:r.request.name,validUntil:r.request.validUntil,amount:r.preview.amount,itemCount:r.preview.snapshot.quote.items.length,warnings:r.preview.warnings,quotationId:r.quotation_id}))};
 });
 const date=z.string().regex(/^\d{4}-\d{2}-\d{2}$/);
 tool('prepare_quotation_proposal','准备建议预览，金额由CRM核算；只创建待确认方案，不保存正式报价、不提交审批、不占库存。需先核实真实商品ID、数量、日期与价格。',{
  name:z.string().trim().min(1).max(200),quotationDate:date.optional(),validUntil:date,
  items:z.array(z.object({productId:number,quantity:z.number().int().min(1).max(1000000),unitPrice:z.number().finite().nonnegative().max(9999999999.99).optional()}).strict()).min(1).max(100),
  reason:z.string().max(500).optional(),remark:z.string().max(1000).optional()
 },async a=>{
  if(!runKey||!/^[A-Za-z0-9-]{8,64}$/.test(runKey))throw new Error('只能在有效的CRM助手处理轮次中准备方案');
  const r=await client.request(base+'/quote-proposals','POST',{...a,runKey});
  return {id:r.id,status:r.status,version:r.version,amount:r.preview.amount,warnings:r.preview.warnings,name:r.request.name,validUntil:r.request.validUntil,itemCount:r.preview.snapshot.quote.items.length,items:r.preview.snapshot.quote.items.slice(0,10),notice:'仅建议预览。请用户在报价方案面板核对完整方案并确认后保存草稿。'};
 },true);
 return server;
}
