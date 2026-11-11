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
    private final CustomerMapper mapper;

    public List<Customer> list(String keyword, String level) {
        return mapper.findAll().stream()
                .filter(c -> match(keyword, c.getName(), c.getPhone(), c.getContact()))
                .filter(c -> level == null || level.isBlank() || level.equals(c.getLevel()))
                .toList();
    }

    public List<Customer> pool(String keyword) {
        var list = mapper.findPool();
        if (keyword == null || keyword.isBlank()) return list;
        return list.stream().filter(c -> match(keyword, c.getName(), c.getPhone())).toList();
    }

    public Customer detail(Long id) {
        var c = mapper.findById(id);
        if (c == null) throw new BusinessException("客户不存在");
        return c;
    }

    @Transactional
    public Customer create(CustomerRequest request) {
        if (request.name() == null || request.name().isBlank()) {
            throw new BusinessException("客户名称不能为空");
        }
        var c = new Customer();
        fill(c, request);
        c.setInPool(0);
        mapper.insert(c);
        return detail(c.getId());
    }

    @Transactional
    public Customer update(Long id, CustomerRequest request) {
        var c = detail(id);
        fill(c, request);
        mapper.update(c);
        return detail(id);
    }

    @Transactional
    public void delete(Long id) {
        detail(id);
        mapper.delete(id);
    }

    @Transactional
    public Customer claim(Long id) {
        var c = detail(id);
        if (c.getInPool() == null || c.getInPool() == 0) {
            throw new BusinessException("该客户不在公海中");
        }
        var login = LoginContext.get();
        c.setInPool(0);
        c.setEnterPoolTime(null);
        c.setPoolReason(null);
        c.setOwnerId(login == null ? null : login.getEmployeeId());
        c.setOwnerName(login == null ? null : login.getName());
        mapper.updatePool(c);
        return detail(id);
    }

    @Transactional
    public Customer toPool(Long id, String reason) {
        var c = detail(id);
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
        c.setIndustry(emptyToNull(request.industry()));
        c.setLevel(emptyToNull(request.level()));
        c.setContact(emptyToNull(request.contact()));
        c.setPhone(emptyToNull(request.phone()));
        c.setOwnerId(request.ownerId());
        c.setOwnerName(emptyToNull(request.ownerName()));
        c.setRemark(emptyToNull(request.remark()));
    }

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
