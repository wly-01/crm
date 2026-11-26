import {McpServer} from '@modelcontextprotocol/sdk/server/mcp.js';
import {z} from 'zod';
import {ListToolsRequestSchema} from '@modelcontextprotocol/sdk/types.js';
import {CrmClient} from './client.js';
export async function createServer(client:CrmClient,sessionId:string){
 const server=new McpServer({name:'muan-order-mcp',version:'1.0.0'},{capabilities:{tools:{}}});const base='/assistant/sessions/'+sessionId;
 const access=await client.request(base+'/order-capabilities');
 const tool=(name:string,description:string,schema:any,call:(a:any)=>Promise<any>)=>server.registerTool(name,{description,inputSchema:schema,annotations:{readOnlyHint:true,destructiveHint:false,openWorldHint:true}},async(a:any)=>{try{return {content:[{type:'text' as const,text:JSON.stringify(await call(a))}]}}catch(e){return {isError:true,content:[{type:'text' as const,text:e instanceof Error?e.message:'查询失败'}]}}});
 const page={page:z.number().int().min(1).max(100000).default(1),pageSize:z.number().int().min(1).max(30).default(10),keyword:z.string().max(100).default(''),status:z.string().max(30).default('')};
 const list=(kind:string,a:any)=>client.request(base+`/operations?kind=${kind}&page=${a.page}&pageSize=${a.pageSize}&keyword=${encodeURIComponent(a.keyword)}&status=${encodeURIComponent(a.status)}`);
 if(access.canReadFulfillment){tool('list_fulfillment_orders','查询当前员工原仓储权限可见订单，不需要绑定客户。',page,a=>list('orders',a));tool('list_return_inspections','查询当前员工可见退货验收记录，不需要客户资料权限。',page,a=>list('returns',a));tool('get_fulfillment_order','查询仓储权限范围内订单发货、签收明细。',{orderId:z.number().int().positive()},a=>client.request(base+'/operations/'+a.orderId));}
 if(access.canReadTickets){tool('list_my_tickets','查询当前员工有权查看的售后工单，复用原负责人/申请人规则。',page,a=>list('tickets',a));tool('get_my_ticket','读取有权访问的售后工单处理记录。',{ticketId:z.number().int().positive()},a=>client.request(base+'/operations/'+a.ticketId+'?ticket=true'));}
 if(!access.canReadOrders){if(!access.canReadTickets&&!access.canReadFulfillment)server.server.setRequestHandler(ListToolsRequestSchema,async()=>({tools:[]}));return server;}
 tool('list_customer_orders','分页查询本会话关联客户的订单，仅返回当前员工可见记录。filter=unshipped查询已确认且尚未发完的订单，unsigned查询已确认且存在未签收批次的订单。total为筛选后数量，不要将一页当作全部。remaining_quantity仅在已确认订单中解释为待发数量。',{page:z.number().int().min(1).max(100000).default(1),pageSize:z.number().int().min(1).max(30).default(10),filter:z.enum(['all','unshipped','unsigned']).default('all')},a=>client.request(base+`/orders?page=${a.page}&pageSize=${a.pageSize}&filter=${a.filter}`));
 tool('get_customer_order_fulfillment','查询当前客户订单的商品、占用数量、已发数量、物流批次和签收状态。草稿或取消订单不可视为待发承诺；不修改订单、库存或签收。',{orderId:z.number().int().positive()},a=>client.request(base+'/orders/'+a.orderId));return server;
}
