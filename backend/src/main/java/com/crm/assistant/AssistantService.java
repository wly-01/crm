package com.crm.assistant;

import com.crm.auth.BusinessAccess;
import com.crm.common.BusinessException;
import com.fasterxml.jackson.databind.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import java.net.URI;
import java.net.http.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;

@Service
public class AssistantService {
 private final JdbcTemplate db; private final BusinessAccess access; private final ObjectMapper json;
 private final TransactionTemplate tx; private final AssistantCustomerService customers;
 private final HttpClient http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
 private final Map<String,InputStream> streams=new ConcurrentHashMap<>();
 private final ExecutorService workers=Executors.newFixedThreadPool(4);
 private final Semaphore slots=new Semaphore(4);
 @Value("${crm.agent.url:http://127.0.0.1:8091}") private String url;
 @Value("${crm.agent.key:}") private String key;
 public AssistantService(JdbcTemplate db,BusinessAccess access,ObjectMapper json,org.springframework.transaction.PlatformTransactionManager manager,AssistantCustomerService customers,AssistantToolPolicy toolPolicy){this.toolPolicy=toolPolicy;this.customers=customers;this.db=db;this.access=access;this.json=json;this.tx=new TransactionTemplate(manager);}
 @jakarta.annotation.PreDestroy void shutdown(){streams.values().forEach(s->{try{s.close();}catch(Exception ignored){}});workers.shutdownNow();}
 private Long owner(){return access.employeeId();}
 private final AssistantToolPolicy toolPolicy;
 private String encode(Object data){try{return json.writeValueAsString(data);}catch(Exception e){throw new BusinessException("助手数据格式错误");}}
 private Object decode(Object data){try{return data==null?null:json.readValue(data.toString(),Object.class);}catch(Exception e){return null;}}
 private Map<String,Object> ownBase(Long id){var rows=db.queryForList("SELECT * FROM crm_ai_session WHERE id=? AND employee_id=? AND archived=0",id,owner());if(rows.isEmpty())throw new BusinessException("会话不存在或不可访问");return rows.get(0);}
 private Map<String,Object> own(Long id){var row=ownBase(id);if(row.get("customer_id")!=null)customers.require(((Number)row.get("customer_id")).longValue());return row;}
 public Long linkedCustomer(Long id){var row=own(id);if(row.get("customer_id")==null)throw new BusinessException("请先关联客户");return ((Number)row.get("customer_id")).longValue();}
 public void linkCustomer(Long id,Long customer){own(id);customers.require(customer);tx.executeWithoutResult(s->{var row=db.queryForMap("SELECT * FROM crm_ai_session WHERE id=? AND employee_id=? FOR UPDATE",id,owner());if(row.get("customer_id")!=null||((Number)row.get("busy")).intValue()!=0||db.queryForObject("SELECT COUNT(*) FROM crm_ai_turn WHERE session_id=?",Integer.class,id)>0)throw new BusinessException("只能为尚未开始对话的会话关联一次客户；更换客户请新建会话");customers.require(customer);db.update("UPDATE crm_ai_session SET customer_id=?,updated_at=NOW() WHERE id=?",customer,id);});}
 public Object list(int page){return list(page,false);}
 public Object list(int page,boolean archived){if(page<1||page>100000)throw new BusinessException("页码无效");long total=db.queryForObject("SELECT COUNT(*) FROM crm_ai_session WHERE employee_id=? AND archived=?",Long.class,owner(),archived?1:0);return Map.of("items",visibleSessionTitles(db.queryForList("SELECT s.id,s.title,s.customer_id,s.archived,s.busy,s.updated_at,(SELECT COUNT(*) FROM crm_ai_turn t WHERE t.session_id=s.id AND t.status='done') AS rounds FROM crm_ai_session s WHERE employee_id=? AND archived=? ORDER BY updated_at DESC,id DESC LIMIT 20 OFFSET ?",owner(),archived?1:0,(page-1)*20)),"total",total,"page",page);}
 private Object visibleSessionTitles(List<Map<String,Object>> rows){for(var row:rows){if(row.get("customer_id")!=null)try{customers.require(((Number)row.get("customer_id")).longValue());}catch(BusinessException e){row.put("title","关联客户已不可访问");row.put("restricted",true);}}return rows;}
 public Object create(){String marker=UUID.randomUUID().toString();db.update("INSERT INTO crm_ai_session(employee_id,title,run_key) VALUES(?,'新会话',?)",owner(),marker);return db.queryForMap("SELECT id,title FROM crm_ai_session WHERE employee_id=? AND run_key=?",owner(),marker);}
 public Object detail(Long id){var rows=db.queryForList("SELECT * FROM crm_ai_session WHERE id=? AND employee_id=?",id,owner());if(rows.isEmpty())throw new BusinessException("会话不存在或不可访问");var session=rows.get(0);if(session.get("customer_id")!=null)customers.require(((Number)session.get("customer_id")).longValue());session.put("summary",decode(session.get("summary")));session.put("rounds",db.queryForObject("SELECT COUNT(*) FROM crm_ai_turn WHERE session_id=? AND status='done'",Integer.class,id));var turns=db.queryForList("SELECT * FROM crm_ai_turn WHERE session_id=? ORDER BY id DESC LIMIT 100",id);Collections.reverse(turns);var events=db.queryForList("SELECT e.id,e.turn_id,e.payload,e.created_at FROM crm_ai_event e JOIN crm_ai_turn t ON t.id=e.turn_id WHERE t.session_id=? ORDER BY e.id DESC LIMIT 300",id);events.forEach(e->e.put("payload",decode(e.get("payload"))));return Map.of("session",session,"turns",turns,"events",events);}
 public record SummaryEdit(Integer index,String text,Object expectedSummary){}
 public Object editSummary(Long id,SummaryEdit r){return tx.execute(status->{own(id);var row=db.queryForMap("SELECT summary,busy,archived FROM crm_ai_session WHERE id=? AND employee_id=? FOR UPDATE",id,owner());if(((Number)row.get("busy")).intValue()!=0||((Number)row.get("archived")).intValue()!=0)throw new BusinessException("请先停止处理或恢复会话");Object current=decode(row.get("summary"));if(!json.valueToTree(decode(encode(current))).equals(json.valueToTree(decode(encode(r.expectedSummary())))))throw new BusinessException("摘要已变化，请刷新后重新编辑");if(!(current instanceof Map<?,?>))throw new BusinessException("尚无可编辑摘要");var summary=new LinkedHashMap<String,Object>((Map<String,Object>)current);var needs=new ArrayList<String>((List<String>)summary.getOrDefault("needs",List.of()));if(r.index()==null||r.index()<0||r.index()>=needs.size()||r.text()==null||r.text().length()>1500)throw new BusinessException("编辑内容或条目无效");if(r.text().isBlank())needs.remove((int)r.index());else needs.set(r.index(),"人工核对："+r.text().trim().replaceFirst("^人工核对：", ""));summary.put("needs",needs);summary.put("manuallyEditedAt",java.time.OffsetDateTime.now().toString());db.update("UPDATE crm_ai_session SET summary=?,updated_at=NOW() WHERE id=?",encode(summary),id);return summary;});}
 public Object rebuildSummary(Long id){return tx.execute(status->{own(id);var locked=db.queryForMap("SELECT archived,busy FROM crm_ai_session WHERE id=? AND employee_id=? FOR UPDATE",id,owner());if(((Number)locked.get("busy")).intValue()!=0||((Number)locked.get("archived")).intValue()!=0)throw new BusinessException("请先停止处理，归档会话需先恢复");var rows=db.queryForList("SELECT id,user_text,created_at FROM crm_ai_turn WHERE session_id=? AND input_mode='customer' ORDER BY id DESC LIMIT 20",id);Collections.reverse(rows);var summary=new LinkedHashMap<String,Object>();summary.put("needs",rows.stream().map(r->"客户原话摘录（待核实）："+r.get("user_text").toString().substring(0,Math.min(1500,r.get("user_text").toString().length()))).toList());summary.put("pending",List.of("本摘要仅按客户原话重建，内部指令与历史AI判断已清除；采购条件及业务状态需重新核实。"));summary.put("suggestedReply","");summary.put("sources",rows.stream().map(r->Map.of("turnId",r.get("id"),"createdAt",r.get("created_at").toString(),"type","客户原话")).toList());summary.put("sourceCount",db.queryForObject("SELECT COUNT(*) FROM crm_ai_turn WHERE session_id=? AND input_mode='customer'",Integer.class,id));summary.put("rebuiltAt",java.time.OffsetDateTime.now().toString());db.update("UPDATE crm_ai_session SET summary=?,updated_at=NOW() WHERE id=?",encode(summary),id);return summary;});}
 public void rename(Long id,String title){own(id);db.update("UPDATE crm_ai_session SET title=?,updated_at=NOW() WHERE id=? AND employee_id=?",title.trim(),id,owner());}
 public void archive(Long id){ownBase(id);if(db.update("UPDATE crm_ai_session SET archived=1,updated_at=NOW() WHERE id=? AND employee_id=? AND busy=0",id,owner())==0)throw new BusinessException("请先停止当前处理");}
 public void restore(Long id){if(db.update("UPDATE crm_ai_session SET archived=0,updated_at=NOW() WHERE id=? AND employee_id=? AND archived=1 AND busy=0",id,owner())!=1)throw new BusinessException("归档会话不存在或不可恢复");}
 public void stop(Long id){ownBase(id);String running=tx.execute(s->{var locked=db.queryForMap("SELECT run_key FROM crm_ai_session WHERE id=? FOR UPDATE",id);String current=Objects.toString(locked.get("run_key"),"");db.update("UPDATE crm_ai_turn SET status='stopped',error_message='用户停止',updated_at=NOW() WHERE session_id=? AND status='running'",id);db.update("UPDATE crm_ai_session SET busy=0,run_key=NULL,updated_at=NOW() WHERE id=?",id);return current;});var input=streams.remove(running);if(input!=null)try{input.close();}catch(IOException ignored){}}
 public Object send(Long id,AssistantController.Message m,String token){
  var session=own(id);
  var previous=db.queryForList("SELECT id,status FROM crm_ai_turn WHERE session_id=? AND request_key=?",id,m.requestKey());
  if(!previous.isEmpty())return previous.get(0);
  if(key.length()<32)throw new BusinessException("AI服务未配置，请按 crm-agent/README.md 配置内部密钥");
  if(!slots.tryAcquire())throw new BusinessException("助手繁忙，请稍后重试");
  final String run=UUID.randomUUID().toString(); final Long turn;
  try {
   turn=tx.execute(s->{
    if(db.update("UPDATE crm_ai_session SET busy=1,run_key=?,updated_at=NOW() WHERE id=? AND employee_id=? AND archived=0 AND busy=0",run,id,owner())!=1)throw new BusinessException("此会话正在处理中，请等待或停止");
    db.update("INSERT INTO crm_ai_turn(session_id,request_key,input_mode,user_text) VALUES(?,?,?,?)",id,m.requestKey(),m.mode(),m.text());
    db.update("UPDATE crm_ai_session SET title=? WHERE id=? AND title='新会话'",m.text().substring(0,Math.min(30,m.text().length())),id);
    return db.queryForObject("SELECT id FROM crm_ai_turn WHERE session_id=? AND request_key=?",Long.class,id,m.requestKey());});
   var recent=db.queryForList("SELECT input_mode,user_text,answer FROM crm_ai_turn WHERE session_id=? AND status='done' AND id<>? ORDER BY id DESC LIMIT 8",id,turn);Collections.reverse(recent);
   var history=new ArrayList<Map<String,String>>();for(var r:recent){history.add(Map.of("role","user","content",("customer".equals(r.get("input_mode"))?"客户原话记录：":"内部提问：")+r.get("user_text")));history.add(Map.of("role","assistant","content",Objects.toString(r.get("answer"),"")));}
   history.replaceAll(h->Map.of("role",h.get("role"),"content",h.get("content").substring(0,Math.min(3000,h.get("content").length()))));
   var body=new HashMap<String,Object>();body.put("allowedTools",toolPolicy.allowed(session.get("customer_id")==null?null:((Number)session.get("customer_id")).longValue()));body.put("previousSummary",decode(session.get("summary")));body.put("text",m.text());body.put("mode",m.mode());body.put("token",token.substring(7));body.put("history",history);body.put("sessionId",id);body.put("runKey",run);body.put("customerId",session.get("customer_id"));
   String payload=encode(body);
   workers.submit(()->execute(id,turn,run,payload));
  }catch(RuntimeException e){slots.release();throw e;}
  return Map.of("id",turn,"status","running");
 }
 private boolean active(Long id,String run){var cid=db.queryForObject("SELECT customer_id FROM crm_ai_session WHERE id=?",Long.class,id);if(cid!=null)customers.require(cid);return db.queryForObject("SELECT COUNT(*) FROM crm_ai_session WHERE id=? AND busy=1 AND run_key=?",Integer.class,id,run)==1;}
 private void execute(Long id,Long turn,String run,String payload){
  boolean complete=false;
  try{
   var actor=new com.crm.auth.LoginUser();actor.setEmployeeId(db.queryForObject("SELECT employee_id FROM crm_ai_session WHERE id=?",Long.class,id));com.crm.auth.LoginContext.set(actor);
   if(!active(id,run))return;
   var req=HttpRequest.newBuilder(URI.create(url+"/run")).timeout(Duration.ofSeconds(180)).header("Authorization","Bearer "+key).header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(payload)).build();
   var response=http.send(req,HttpResponse.BodyHandlers.ofInputStream());
   try(var input=response.body()){
    if(response.statusCode()!=200)throw new BusinessException("AI服务拒绝请求，请检查内部配置");
    streams.put(run,input);
    if(!active(id,run))return;
    // BodyHandlers.ofInputStream has no read deadline: close stalled streams separately.
    var timeout=CompletableFuture.delayedExecutor(180,TimeUnit.SECONDS);
    timeout.execute(()->{try{input.close();}catch(IOException ignored){}});
    var reader=new BufferedReader(new InputStreamReader(input,StandardCharsets.UTF_8));String line;int count=0;
    while((line=reader.readLine())!=null){
     if(!active(id,run))return;
     if(line.length()>100000||++count>100)throw new BusinessException("AI响应超过限制");
     var event=json.readTree(line);String kind=event.path("kind").asText();
     if("result".equals(kind)){
      var data=event.path("data");if(!data.path("answer").isTextual()||!data.path("needs").isArray()||!data.path("pending").isArray())throw new BusinessException("AI回答格式无效");
      tx.executeWithoutResult(s->{db.queryForMap("SELECT id FROM crm_ai_session WHERE id=? FOR UPDATE",id);if(!active(id,run))return;db.update("UPDATE crm_ai_turn SET answer=?,status='done',updated_at=NOW() WHERE id=? AND status='running'",data.path("answer").asText(),turn);db.update("UPDATE crm_ai_session SET summary=?,busy=0,run_key=NULL,updated_at=NOW() WHERE id=? AND run_key=?",data.toString(),id,run);});complete=true;break;
     }
     if("error".equals(kind))throw new BusinessException(event.path("message").asText("AI处理失败"));
     if("tool".equals(kind)||"status".equals(kind))db.update("INSERT INTO crm_ai_event(turn_id,payload) VALUES(?,?)",turn,event.toString());
    }
   }
   if(!complete)throw new BusinessException("AI服务响应中断，请重试");
  }catch(Exception e){String message=e instanceof BusinessException?e.getMessage():"AI服务连接失败或超时，请检查服务后重试";tx.executeWithoutResult(s->{db.update("UPDATE crm_ai_turn SET status='failed',error_message=?,updated_at=NOW() WHERE id=? AND status='running'",message.substring(0,Math.min(500,message.length())),turn);db.update("UPDATE crm_ai_session SET busy=0,run_key=NULL,updated_at=NOW() WHERE id=? AND run_key=?",id,run);});}
  finally{com.crm.auth.LoginContext.clear();streams.remove(run);slots.release();}
 }
}
