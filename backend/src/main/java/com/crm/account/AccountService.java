package com.crm.account;
import com.crm.auth.BusinessAccess;
import com.crm.common.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import java.util.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Service @RequiredArgsConstructor
public class AccountService {
 private final AccountMapper db;
 private final com.crm.credit.CreditService credit;
 private final com.crm.auth.DataScope scope;
 private final BusinessAccess access;
 public record Receipt(String requestKey,BigDecimal amount,LocalDate receivedDate,String method,String referenceNo,String reason,Long legacyId) {}
 public record Due(LocalDate date,String reason) {}
 public record Reason(String reason) {}
 public boolean canWrite(){return access.admin() || access.roleCodes().contains("ROLE_FINANCE");}
 private boolean canRead(Map<String,Object> row){return scope.readOrder(scope.number(row.get("owner_id")));}
 private static void check(boolean valid,String message){if(!valid)throw new BusinessException(message);}
 public static BigDecimal money(Object value){return new BigDecimal(value.toString());}
 private void reason(String reason){check(reason!=null && !reason.isBlank() && reason.length()<=400,"请填写400字以内的原因或说明");}
 private void write(){check(canWrite(),"仅系统管理员和财务可登记回款、变更账期或作废凭证");}
 public Map<String,Object> account(Long id){var row=db.account(id);check(row!=null && canRead(row),"订单不存在或没有查看权限");decorate(row);return row;}
 private Map<String,Object> lock(Long id){var row=db.lockOrder(id);check(row!=null && canRead(row) && "已确认".equals(row.get("status")),"只有已确认且有权限的订单可以进行收款操作");credit.lockCustomer(row);return row;}
 private void decorate(Map<String,Object> row){
  var due=row.get("payment_due_date");LocalDate date=due==null?null:LocalDate.parse(due.toString().substring(0,10));boolean owing=money(row.get("outstanding_amount")).signum()>0;
  row.put("payment_status",!"已确认".equals(row.get("status"))?"未生效":money(row.get("refunded_amount")).compareTo(money(row.get("received_amount")))>0?"待核对":money(row.get("overpaid_amount")).signum()>0?"待退余款":!owing?"已结清":date!=null && date.isBefore(LocalDate.now())?"已逾期":money(row.get("received_amount")).signum()>0?"部分回款":"待回款");
  row.put("due_soon",owing && date!=null && !date.isBefore(LocalDate.now()) && !date.isAfter(LocalDate.now().plusDays(7)));
 }
 public List<Map<String,Object>> list(){var rows=db.list().stream().filter(this::canRead).toList();rows.forEach(this::decorate);return rows;}
 public Map<String,Object> summary(String period){
  check(List.of("month","quarter","year").contains(period),"统计周期不正确");LocalDate today=LocalDate.now(),start=today.withDayOfMonth(1);if(period.equals("quarter"))start=start.withMonth((today.getMonthValue()-1)/3*3+1);if(period.equals("year"))start=start.withMonth(1);LocalDate end=today.plusDays(1),begin=start;
  var all=list();var visible=new HashSet<Long>();all.forEach(r->visible.add(((Number)r.get("id")).longValue()));
  var cohort=all.stream().filter(r->"已确认".equals(r.get("status")) && r.get("confirmed_at")!=null).filter(r->{LocalDate day=LocalDate.parse(r.get("confirmed_at").toString().substring(0,10));return !day.isBefore(begin) && day.isBefore(end);}).toList();
  var totals=new LinkedHashMap<String,Object>();for(String key:List.of("payable_amount","returned_amount","net_amount","outstanding_amount"))totals.put(key,cohort.stream().map(r->money(r.get(key))).reduce(BigDecimal.ZERO,BigDecimal::add));
  totals.put("received_amount",db.periodReceipts(start,end).stream().filter(r->visible.contains(((Number)r.get("order_id")).longValue())).map(r->money(r.get("amount"))).reduce(BigDecimal.ZERO,BigDecimal::add));
  totals.put("refunded_amount",db.periodRefunds(start,end).stream().filter(r->visible.contains(((Number)r.get("order_id")).longValue())).map(r->money(r.get("amount"))).reduce(BigDecimal.ZERO,BigDecimal::add));
  return Map.of("start",start,"end",today,"totals",totals,"orders",cohort);
 }
 public Map<String,Object> detail(Long id){var row=account(id);return Map.of("account",row,"receipts",db.receipts(id),"settlements",db.settlements(id),"events",db.events(id),"legacy",canWrite()?db.legacy(row.get("customer_name").toString()).stream().filter(p->scope.readLegacy(p.get("contract_no").toString())).toList():List.of(),"canWrite",canWrite());}
 @Transactional(isolation=Isolation.READ_COMMITTED) public void receive(Long id,Receipt r){
  write();var order=lock(id);reason(r.reason());check(r.requestKey()!=null && r.requestKey().matches("[a-zA-Z0-9-]{16,64}"),"请求标识无效，请重新打开回款窗口");check(r.receivedDate()!=null && !r.receivedDate().isAfter(LocalDate.now()),"请填写实际收款日期，不能晚于今天");
  check(r.referenceNo()!=null && !r.referenceNo().isBlank() && r.referenceNo().length()<=100,"请填写100字以内的实际收款凭证号");String reference=r.referenceNo().trim();check(db.duplicate(r.requestKey(),reference)==0,"该凭证或回款已登记，请刷新核对");
  BigDecimal amount=r.amount();if(r.legacyId()!=null){var legacy=db.lockLegacy(r.legacyId());check(legacy!=null && scope.readLegacy(legacy.get("contract_no").toString()) && order.get("customer_name").equals(legacy.get("customer_name")) && db.legacyUsed(r.legacyId())==0,"历史回款不存在、客户不匹配或已关联订单");amount=money(legacy.get("received"));check(r.amount()!=null && amount.compareTo(r.amount())==0,"历史回款金额已变化，请刷新核对");}
  check(amount!=null && amount.signum()>0 && amount.scale()<=2,"收款金额须大于0且最多两位小数");check(List.of("银行转账","微信","支付宝","现金","历史凭证").contains(r.method()==null?"":r.method()),"收款方式不正确");
  var balance=db.account(id);check(amount.compareTo(money(balance.get("outstanding_amount")))<=0,"收款金额超过该订单剩余应收，请核对退货及已收款");
  var row=new HashMap<String,Object>();row.put("orderId",id);row.put("requestKey",r.requestKey());row.put("amount",amount);row.put("receivedDate",r.receivedDate());row.put("method",r.method());row.put("referenceNo",reference);row.put("reason",r.reason().trim());row.put("legacyId",r.legacyId());row.put("employeeId",access.employeeId());
  try{db.insert(row);}catch(org.springframework.dao.DuplicateKeyException e){throw new BusinessException("该回款凭证或历史记录已关联，请刷新核对");}db.event(id,r.legacyId()==null?"登记回款":"关联历史回款",r.reason().trim(),access.employeeId());
 }
 @Transactional(isolation=Isolation.READ_COMMITTED) public void voidReceipt(Long id,Long receiptId,Reason r){write();lock(id);reason(r.reason());var receipt=db.lockReceipt(id,receiptId);check(receipt!=null && "有效".equals(receipt.get("status")),"回款不存在或已作废");var balance=db.account(id);check(money(balance.get("received_amount")).subtract(money(receipt.get("amount"))).compareTo(money(balance.get("refunded_amount")))>=0,"作废后收款不足以支持已登记退款，不能作废");db.voidReceipt(receiptId,r.reason().trim(),access.employeeId());db.event(id,"作废回款","凭证#"+receiptId+"："+r.reason().trim(),access.employeeId());}
 @Transactional(isolation=Isolation.READ_COMMITTED) public void due(Long id,Due r){write();var order=lock(id);reason(r.reason());db.due(id,r.date());db.event(id,"变更收款期限",String.valueOf(order.get("payment_due_date"))+" → "+r.date()+"；"+r.reason().trim(),access.employeeId());}
 // 退货已验收冲减应收。待结算金额中，只有真实已收款才能作为现金退还。
 public Map<String,Object> settlement(Long orderId,BigDecimal total){var a=db.account(orderId);BigDecimal cash=money(a.get("received_amount")).subtract(money(a.get("refunded_amount"))).max(BigDecimal.ZERO);BigDecimal owedBefore=money(a.get("net_amount")).add(total).subtract(cash).max(BigDecimal.ZERO);BigDecimal minCash=total.subtract(owedBefore.min(total));BigDecimal maxCash=total.min(cash);return Map.of("minCash",minCash,"maxCash",maxCash,"defaultCash",minCash,"defaultCredit",total.subtract(minCash),"availableCash",cash);}
 public void checkPrice(Long id,BigDecimal amount){check(amount!=null,"请填写调整后的金额");var a=db.account(id);check(amount.compareTo(money(a.get("received_amount")).subtract(money(a.get("refunded_amount"))))>=0,"调整后的订单金额不能低于净收款，请先核对回款记录");}
 public void checkCancel(Long id){check(money(db.account(id).get("received_amount")).signum()==0,"订单已有有效回款，不能直接取消；请先核对并作废错误回款或走退货结算");}
}
