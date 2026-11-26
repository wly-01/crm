package com.crm.customer;

import com.crm.auth.LoginContext;
import com.crm.common.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CustomerService {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private final org.springframework.jdbc.core.JdbcTemplate industryDb;
    public List<String> industries(){return industryDb.queryForList("SELECT name FROM crm_customer_industry ORDER BY created_at,name",String.class);}
    private void rememberIndustry(Customer c){if(c.getIndustry()!=null)industryDb.update("INSERT IGNORE INTO crm_customer_industry(name) VALUES(?)",c.getIndustry());}
    private final CustomerMapper mapper;
    private final com.crm.auth.DataScope scope;
    private final com.crm.auth.DataScopeMapper scopeDb;

    public List<Customer> list(String keyword, String level) {
        return mapper.findAll().stream()
                .filter(c->scope.readCustomer(c.getOwnerId()))
                .filter(c -> match(keyword, c.getName(), c.getPhone(), c.getContact()))
                .filter(c -> level == null || level.isBlank() || level.equals(c.getLevel()))
                .map(this::scopedTotals).toList();
    }

    public List<Customer> pool(String keyword) {
        if(!scope.publicPool())throw new BusinessException("没有客户公海访问权限");
        var list = mapper.findPool();
        list.forEach(c->{c.setPurchaseAmount(null);c.setPurchaseCount(null);c.setLastPurchase(null);});
        if (keyword == null || keyword.isBlank()) return list;
        return list.stream().filter(c -> match(keyword, c.getName(), c.getPhone())).toList();
    }

    public Customer detail(Long id) {
        var c = mapper.findById(id);
        if (c == null || !scope.readCustomer(c.getOwnerId())) throw new BusinessException("客户不存在或超出数据权限范围");
        return scopedTotals(c);
    }

    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public Customer create(CustomerRequest request) {
        if (request.name() == null || request.name().isBlank()) {
            throw new BusinessException("客户名称不能为空");
        }
        var c = new Customer();
        fill(c, request);
        c.setInPool(0);
        mapper.insert(c);
        rememberIndustry(c);
        return detail(c.getId());
    }

    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public Customer update(Long id, CustomerRequest request) {
        mapper.lockCustomer(id);
        var c = detail(id);
        scope.requireCustomer(id,true);
        fill(c, request);
        mapper.update(c);
        rememberIndustry(c);
        return detail(id);
    }

    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public void delete(Long id) {
        mapper.lockCustomer(id);detail(id);scope.requireCustomer(id,true);
        if(mapper.orderCount(id)>0) throw new BusinessException("客户已有销售订单、复购计划或线索转化关联，不能删除");
        mapper.delete(id);
    }

    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public Customer claim(Long id) {
        if(!scope.publicPool())throw new BusinessException("没有领取公海客户的权限");
        mapper.lockCustomer(id);
        var c = mapper.findById(id);if(c==null)throw new BusinessException("客户不存在");
        if (c.getInPool() == null || c.getInPool() == 0) {
            throw new BusinessException("该客户不在公海中");
        }
        var login = LoginContext.get();
        c.setInPool(0);
        c.setEnterPoolTime(null);
        c.setPoolReason(null);
        c.setOwnerId(login == null ? null : login.getEmployeeId());
        var owner=mapper.ownerById(login.getEmployeeId());
        c.setOwnerName(owner==null?login.getName():owner.name());
        mapper.updatePool(c);
        return detail(id);
    }

    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public Customer toPool(Long id, String reason) {
        var c = detail(id);scope.requireCustomer(id,true);
        c.setInPool(1);
        c.setEnterPoolTime(LocalDateTime.now().format(FMT));
        c.setPoolReason(reason == null || reason.isBlank() ? "跟进超期释放" : reason);
        c.setOwnerId(null);
        c.setOwnerName(null);
        mapper.updatePool(c);
        return detail(id);
    }

    private void fill(Customer c, CustomerRequest request) {
        c.setName(request.name());
        String industry=request.industry()==null?null:request.industry().trim();
        if(industry!=null&&industry.length()>100)throw new BusinessException("行业名称最多100字");
        c.setIndustry(emptyToNull(industry));
        c.setLevel(emptyToNull(request.level()));
        c.setContact(emptyToNull(request.contact()));
        c.setPhone(emptyToNull(request.phone()));
        CustomerMapper.Owner owner=null;
        if(request.ownerId()!=null) {
            owner=mapper.ownerById(request.ownerId());
            if(owner==null) throw new BusinessException("请选择正常在职的负责人");
        } else if(request.ownerName()!=null && !request.ownerName().isBlank()) {
            var matches=mapper.ownersByName(request.ownerName().trim());
            if(matches.size()!=1) throw new BusinessException("负责人不存在或重名，请通过员工编号选择负责人");
            owner=matches.get(0);
        } else if(c.getOwnerId()!=null) owner=mapper.ownerById(c.getOwnerId());
        else if(LoginContext.get()!=null) owner=mapper.ownerById(LoginContext.get().getEmployeeId());
        Long next=owner==null?c.getOwnerId():owner.id();
        if(!scope.writeCustomer(next))throw new BusinessException("不能将客户分配给数据范围以外的负责人");
        c.setOwnerId(next);
        if(owner!=null)c.setOwnerName(owner.name());
        c.setRemark(emptyToNull(request.remark()));
    }

    private Customer scopedTotals(Customer c){c.setCanWrite(scope.writeCustomer(c.getOwnerId()) && !Integer.valueOf(1).equals(c.getInPool()));var orders=scopeDb.customerOrders(c.getId()).stream().filter(o->"已确认".equals(o.get("status")) && scope.readOrder(scope.number(o.get("owner_id")))).toList();c.setPurchaseCount(orders.size());c.setPurchaseAmount(orders.stream().map(o->(java.math.BigDecimal)o.get("net_amount")).reduce(new java.math.BigDecimal("0.00"),java.math.BigDecimal::add));c.setLastPurchase(orders.stream().filter(o->o.get("confirmed_at")!=null).map(o->o.get("confirmed_at").toString().substring(0,10)).max(String::compareTo).orElse(null));return c;}

    private boolean match(String keyword, String... fields) {
        if (keyword == null || keyword.isBlank()) return true;
        for (String f : fields) {
            if (f != null && f.contains(keyword.trim())) return true;
        }
        return false;
    }

    private String emptyToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
