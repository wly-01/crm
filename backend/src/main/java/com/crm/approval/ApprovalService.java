package com.crm.approval;

import com.crm.auth.LoginContext;
import com.crm.common.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ApprovalService {
    private final ApprovalMapper mapper;

    public List<Approval> list(String tab) {
        var all = mapper.findAll();
        if (tab == null || tab.isBlank() || "todo".equals(tab)) {
            // 待我审批：审批中的（简化处理，返回全部审批中）
            return all.stream().filter(a -> "审批中".equals(a.getStatus())).toList();
        }
        if ("done".equals(tab)) {
            return all.stream().filter(a -> !"审批中".equals(a.getStatus())).toList();
        }
        // mine：我发起的
        var login = LoginContext.get();
        if (login == null) return List.of();
        return all.stream().filter(a -> login.getName() != null && login.getName().equals(a.getApplicant())).toList();
    }

    public Approval detail(Long id) {
        var a = mapper.findById(id);
        if (a == null) throw new BusinessException("审批不存在");
        return a;
    }

    @Transactional
    public Approval create(ApprovalRequest request) {
        if (request.title() == null || request.title().isBlank()) {
            throw new BusinessException("审批标题不能为空");
        }
        var a = new Approval();
        a.setType(request.type() == null || request.type().isBlank() ? "合同审批" : request.type());
        a.setTitle(request.title());
        var login = LoginContext.get();
        a.setApplicant(request.applicant() == null ? (login == null ? null : login.getName()) : request.applicant());
        a.setStatus("审批中");
        mapper.insert(a);
        return detail(a.getId());
    }

    @Transactional
    public Approval approve(Long id, boolean pass) {
        var a = detail(id);
        if (!"审批中".equals(a.getStatus())) {
            throw new BusinessException("该审批已处理");
        }
        mapper.updateStatus(id, pass ? "已通过" : "已驳回");
        return detail(id);
    }
}
