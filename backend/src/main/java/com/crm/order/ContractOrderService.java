package com.crm.order;

import com.crm.auth.*;
import com.crm.common.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.*;

@Service @RequiredArgsConstructor
public class ContractOrderService {
    private final ContractOrderMapper db;
    private final com.crm.approval.ContractApprovalService contractApproval;
    private final BusinessAccess access;
    private final DataScope scope;
    private static Long id(Object n){return n instanceof Number v?v.longValue():null;}
    private static void check(boolean ok,String message){if(!ok)throw new BusinessException(message);}
    private boolean readable(Map<String,Object> c){return c!=null && scope.readOrder(id(c.get("owner_id")));}
    private boolean selectable(Map<String,Object> c){return List.of("待签署","执行中").contains(c.get("status"));}
    private void orderWrite(Map<String,Object> o){
        check(o!=null && scope.writeOrder(id(o.get("owner_id"))) &&
                (access.admin()||access.sales()||access.operator()||access.roleCodes().contains("ROLE_ORDER_SPECIALIST")),"订单不存在或没有维护权限");
        check(List.of("草稿","已确认").contains(o.get("status")),"已取消订单不能变更合同");
    }
    public List<Map<String,Object>> options(Long customerId){
        check(customerId!=null,"请先选择客户");scope.requireCustomer(customerId,false);
        return db.contracts(customerId).stream().filter(this::readable).filter(this::selectable).filter(c->{try{contractApproval.requireExecutable(id(c.get("id")));return true;}catch(BusinessException e){return false;}})
                .map(c->Map.<String,Object>of("id",c.get("id"),"no",c.get("contract_no"),"status",c.get("status"),"amount",c.get("amount"))).toList();
    }
    public void mask(Map<String,Object> order){
        if(order.get("contract_id")==null)return;
        boolean allowed=scope.readOrder(id(order.get("contract_owner_id")));
        order.put("contract_readable",allowed);
        if(!allowed){order.put("contract_no","已关联（无合同查看权限）");order.remove("contract_status");}
        order.remove("contract_owner_id");
    }
    @Transactional
    public void bind(Long orderId,Long requested,String reason){
        var o=db.lockOrder(orderId);orderWrite(o);
        Long previous=db.contractId(orderId);
        if(Objects.equals(previous,requested)){db.snapshot(orderId,requested);return;}
        check(reason!=null&&!reason.isBlank()&&reason.length()<=500,"请填写500字以内的合同关联原因");
        Map<Long,Map<String,Object>> contracts=new HashMap<>();
        java.util.stream.Stream.of(previous,requested).filter(Objects::nonNull).distinct().sorted().forEach(cid->contracts.put(cid,db.lockContract(cid)));
        var old=contracts.get(previous);var next=contracts.get(requested);
        if(previous!=null)check(readable(old),"没有原合同的查看权限，不能变更关联");
        if(requested!=null){
            check(readable(next),"合同不存在或超出数据权限范围");
            check(Objects.equals(id(next.get("customer_id")),id(o.get("customer_id"))),"只能关联同一客户的合同，不能按客户名称猜测关联");
            check(selectable(next),"已完成或已终止的合同不能新增订单关联");
            contractApproval.requireExecutable(requested);
            db.link(orderId,requested,access.employeeId());
        } else db.unlink(orderId);
        db.snapshot(orderId,requested);
        db.event(orderId,previous,requested,old==null?null:old.get("contract_no").toString(),next==null?null:next.get("contract_no").toString(),reason.trim(),access.employeeId());
    }
    public void confirm(Long orderId){
        Long cid=db.contractId(orderId);if(cid==null)return;
        var c=db.lockContract(cid);
        contractApproval.requireExecutable(cid);
        check(readable(c),"关联合同不存在或没有查看权限");
        check(selectable(c),"关联合同已完成或终止，请先核对合同再确认订单");
    }
    public List<Map<String,Object>> history(Long orderId){
        return db.events(orderId).stream().map(e->{
            var row=new HashMap<>(e);
            for(String prefix:List.of("before","after")){
                Long cid=id(row.get(prefix+"_contract_id"));
                if(cid!=null&&!readable(db.contract(cid)))row.put(prefix+"_no","无合同查看权限");
            }
            return (Map<String,Object>)row;
        }).toList();
    }
    private BigDecimal sum(List<Map<String,Object>> rows,String key){return rows.stream().map(r->new BigDecimal(Objects.toString(r.get(key),"0"))).reduce(BigDecimal.ZERO,BigDecimal::add);}
    @Transactional(readOnly=true)
    public Map<String,Object> overview(Long contractId){
        var c=db.contract(contractId);check(readable(c),"合同不存在或超出数据权限范围");
        var rows=db.orders(contractId).stream().filter(o->scope.readOrder(id(o.get("owner_id")))).toList();
        var confirmed=rows.stream().filter(o->"已确认".equals(o.get("status"))).toList();
        var summary=new LinkedHashMap<String,Object>();summary.put("orderCount",rows.size());summary.put("confirmedCount",confirmed.size());
        for(String key:List.of("payable_amount","returned_amount","net_amount","received_amount","refunded_amount","net_received","outstanding_amount"))summary.put(key,sum(confirmed,key));
        return Map.of("contract",Map.of("id",c.get("id"),"no",c.get("contract_no"),"status",c.get("status"),"amount",c.get("amount")),"orders",rows,"summary",summary);
    }
    public int references(Long contractId){return db.references(contractId);}
}
