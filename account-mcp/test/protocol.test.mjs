import test from 'node:test';
import assert from 'node:assert/strict';
import {Client} from '@modelcontextprotocol/sdk/client/index.js';
import {InMemoryTransport} from '@modelcontextprotocol/sdk/inMemory.js';
import {createServer} from '../dist/server.js';
test('permission-filtered tools, session-bound read-only routing',async()=>{
 for(const allowed of [false,true]){
  const seen=[];const crm={request:async(path)=>{seen.push(path);return path.endsWith('account-capabilities')?{canReadAccounts:allowed}:{items:[],total:0}}};
  const server=await createServer(crm,'42');const client=new Client({name:'test',version:'1'});const [a,b]=InMemoryTransport.createLinkedPair();await server.connect(a);await client.connect(b);
  try{const {tools}=await client.listTools();assert.equal(tools.length,allowed?2:0);assert.ok(tools.every(t=>t.annotations.readOnlyHint));
   if(allowed){await client.callTool({name:'list_customer_accounts',arguments:{}});assert.equal(seen.at(-1),'/assistant/sessions/42/accounts?page=1&pageSize=10&filter=all');await client.callTool({name:'get_order_account',arguments:{orderId:9}});assert.equal(seen.at(-1),'/assistant/sessions/42/orders/9/account?page=1&pageSize=10');const invalid=await client.callTool({name:'list_customer_accounts',arguments:{page:0}});assert.equal(invalid.isError,true);}
  }finally{await client.close();await server.close();}
 }
});
