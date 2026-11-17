package com.crm.analytics;
import com.crm.common.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import java.time.LocalDate;
import java.util.*;
import java.nio.charset.StandardCharsets;

@RestController @RequestMapping("/api/analytics") @RequiredArgsConstructor
public class AnalyticsController {
 private final AnalyticsService service;
 @GetMapping("/{kind}") public ApiResponse<?> report(@PathVariable String kind,@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate start,@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate end,@RequestParam(required=false) Long departmentId,@RequestParam(required=false) Long ownerId,@RequestParam(required=false) String metric,@RequestParam(required=false) String group,@RequestParam(required=false) String value){return ApiResponse.ok(service.report(kind,start,end,departmentId,ownerId,metric,group,value));}
 @GetMapping("/{kind}/export") public ResponseEntity<byte[]> export(@PathVariable String kind,@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate start,@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate end,@RequestParam(required=false) Long departmentId,@RequestParam(required=false) Long ownerId,@RequestParam(required=false) String metric,@RequestParam(required=false) String group,@RequestParam(required=false) String value){
  var report=service.report(kind,start,end,departmentId,ownerId,metric,group,value);
  @SuppressWarnings("unchecked") var rows=(List<Map<String,Object>>)report.get("rows");
  Map<String,String> columns=new LinkedHashMap<>();String[][] defs={{"type","记录类型"},{"name","客户或线索"},{"orderNo","订单号"},{"department","当前部门"},{"owner","当前负责人"},{"eventAt","日期"},{"level","客户等级"},{"vip","VIP资格"},{"count","期间订单数"},{"gross","原成交额"},{"returned","已验收退货"},{"net","当前净销售额"},{"received","实际回款"},{"refund","实际退款"},{"credit","冲减欠款"},{"outstanding","当前未收"},{"actor","执行人"},{"method","跟进方式"},{"content","沟通内容"},{"next","下次联系"},{"status","线索状态"},{"stage","当前阶段"},{"link","转化关联"},{"contactedAt","首次联系记录时间"},{"convertedAt","转化记录时间"},{"last","最近确认订单"}};
  for(var d:defs)if(rows.stream().anyMatch(r->r.containsKey(d[0])))columns.put(d[0],d[1]);if(columns.isEmpty())columns.put("name","暂无符合条件的记录");
  StringBuilder csv=new StringBuilder("\uFEFF");csv.append(String.join(",",columns.values().stream().map(AnalyticsController::cell).toList())).append("\r\n");for(var r:rows)csv.append(String.join(",",columns.keySet().stream().map(k->cell(r.get(k))).toList())).append("\r\n");
  return ResponseEntity.ok().contentType(new MediaType("text","csv",StandardCharsets.UTF_8)).header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=analytics-"+kind+".csv").body(csv.toString().getBytes(StandardCharsets.UTF_8));
 }
 static String cell(Object value){String s=value==null?"":value.toString();if(s.matches("(?s)^[\\s]*[=+@\\-].*")||s.startsWith("\t")||s.startsWith("\r"))s="'"+s;return "\""+s.replace("\"","\"\"")+"\"";}
}
