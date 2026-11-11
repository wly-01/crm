package com.crm.lead;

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
public class LeadService {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private final LeadMapper mapper;

    public List<Lead> list(String keyword, String source, String status) {
        var list = mapper.findAll();
        return list.stream()
                .filter(l -> match(keyword, l.getName(), l.getCompany(), l.getContact()))
                .filter(l -> source == null || source.isBlank() || source.equals(l.getSource()))
                .filter(l -> status == null || status.isBlank() || status.equals(l.getStatus()))
                .toList();
    }

    public List<Lead> pool(String keyword) {
        var list = mapper.findPool();
        if (keyword == null || keyword.isBlank()) return list;
        return list.stream()
                .filter(l -> match(keyword, l.getName(), l.getCompany(), l.getContact()))
                .toList();
    }

    public Lead detail(Long id) {
        var lead = mapper.findById(id);
        if (lead == null) throw new BusinessException("线索不存在");
        return lead;
    }

    @Transactional
    public Lead create(LeadRequest request) {
        if (request.name() == null || request.name().isBlank()) {
            throw new BusinessException("线索名称不能为空");
        }
        var lead = new Lead();
        fill(lead, request);
        lead.setInPool(0);
        lead.setStatus(request.status() == null || request.status().isBlank() ? "新线索" : request.status());
        mapper.insert(lead);
        return detail(lead.getId());
    }

    @Transactional
    public Lead update(Long id, LeadRequest request) {
        var lead = detail(id);
        fill(lead, request);
        mapper.update(lead);
        return detail(id);
    }

    @Transactional
    public void delete(Long id) {
        detail(id);
        mapper.delete(id);
    }

    // 领取线索：从线索池分配给当前登录人
    @Transactional
    public Lead claim(Long id) {
        var lead = detail(id);
        if (lead.getInPool() == null || lead.getInPool() == 0) {
            throw new BusinessException("该线索不在线索池中");
        }
        var login = LoginContext.get();
        lead.setInPool(0);
        lead.setEnterPoolTime(null);
        lead.setPoolReason(null);
        lead.setOwnerId(login == null ? null : login.getEmployeeId());
        lead.setOwnerName(login == null ? null : login.getName());
        mapper.updatePool(lead);
        return detail(id);
    }

    // 转入线索池
    @Transactional
    public Lead toPool(Long id, String reason) {
        var lead = detail(id);
        lead.setInPool(1);
        lead.setEnterPoolTime(LocalDateTime.now().format(FMT));
        lead.setPoolReason(reason == null || reason.isBlank() ? "无人跟进超期" : reason);
        lead.setOwnerId(null);
        lead.setOwnerName(null);
        mapper.updatePool(lead);
        return detail(id);
    }

    private void fill(Lead lead, LeadRequest request) {
        lead.setName(request.name());
        lead.setCompany(emptyToNull(request.company()));
        lead.setContact(emptyToNull(request.contact()));
        lead.setSource(emptyToNull(request.source()));
        lead.setStatus(request.status());
        lead.setOwnerId(request.ownerId());
        lead.setOwnerName(emptyToNull(request.ownerName()));
        lead.setRemark(emptyToNull(request.remark()));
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
