import {test} from 'node:test';
import assert from 'node:assert/strict';
import http from 'node:http';
import {CrmClient} from '../dist/client.js';
test('CRM credential, business errors and HTTP errors',async()=>{
 await assert.rejects(new CrmClient('http://localhost/api','').request('/products'),/CRM_API_TOKEN/);
 assert.throws(()=>new CrmClient('file:///tmp','x'),/Invalid/);
 const s=http.createServer((req,res)=>{res.setHeader('Content-Type','application/json');if(req.url==='/unauthorized'){res.writeHead(401).end('{}');return;}res.end(JSON.stringify({code:400,message:'没有权限',data:null}));});
 await new Promise(r=>s.listen(0,'127.0.0.1',r));
 try{const c=new CrmClient(`http://127.0.0.1:${s.address().port}`,'secret');await assert.rejects(c.request('/products'),/没有权限/);await assert.rejects(c.request('/unauthorized'),/HTTP 401/);}finally{await new Promise(r=>s.close(r));}
});
