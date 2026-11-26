import {McpServer} from '@modelcontextprotocol/sdk/server/mcp.js';
import {z} from 'zod';
import {CrmClient} from './client.js';

export function createServer(client:CrmClient,sessionId:string){
 const server=new McpServer({name:'muan-customer-mcp',version:'1.0.0'});
 const base='/assistant/sessions/'+sessionId;
 const tool=(name:string,description:string,schema:any,call:(a:any)=>Promise<any>)=>{
  server.registerTool(name,{description,inputSchema:schema,annotations:{readOnlyHint:true,destructiveHint:false,openWorldHint:true}},async(args:any)=>{
   try{return {content:[{type:'text' as const,text:JSON.stringify(await call(args))}]};}
   catch(e){return {isError:true,content:[{type:'text' as const,text:e instanceof Error?e.message:'查询失败'}]};}
  });
 };
 const page={page:z.number().int().min(1).max(100000).default(1),pageSize:z.number().int().min(1).max(50).default(10)};
 tool('get_linked_customer','读取本会话明确关联的客户概况；不返回电话、邮箱或未授权订单汇总。',{},async()=>{
  const result=await client.request(base+'/customer-context');
  const c=result.customer;
  return {customer:{id:c.id,name:c.name,industry:c.industry,level:c.level,contact:c.contact,owner_name:c.owner_name,last_follow_time:c.last_follow_time,vip:c.vip},canReadPrices:result.canReadPrices};
 });
 tool('list_customer_follows','分页读取当前会话关联客户的真实跟进记录，包含线索转化前已继承的记录。',page,a=>client.request(base+`/customer-follows?page=${a.page}&pageSize=${a.pageSize}`));
 tool('list_customer_prices','分页读取当前会话客户的历史成交价。仅返回当前账号有订单权限的记录，注意旧版本和订单状态。',page,a=>client.request(base+`/customer-prices?page=${a.page}&pageSize=${a.pageSize}`));
 return server;
}
