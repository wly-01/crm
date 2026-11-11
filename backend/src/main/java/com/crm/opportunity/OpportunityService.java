package com.crm.opportunity;

import com.crm.common.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class OpportunityService {
    private final OpportunityMapper mapper;

    public List<Opportunity> list(String keyword, String stage) {
        return mapper.findAll().stream()
                .filter(o -> match(keyword, o.getName(), o.getCustomer()))
                .filter(o -> stage == null || stage.isBlank() || stage.equals(o.getStage()))
                .toList();
    }

    public List<StageStat> stageStats() {
        return mapper.stageStats();
    }

    public Opportunity detail(Long id) {
        var o = mapper.findById(id);
        if (o == null) throw new BusinessException("商机不存在");
        return o;
    }

    @Transactional
    public Opportunity create(OpportunityRequest request) {
        if (request.name() == null || request.name().isBlank()) {
            throw new BusinessException("商机名称不能为空");
        }
        var o = new Opportunity();
        fill(o, request);
        if (o.getStage() == null) o.setStage("初步接洽");
        mapper.insert(o);
        return detail(o.getId());
    }

    @Transactional
    public Opportunity update(Long id, OpportunityRequest request) {
        detail(id);
        var o = new Opportunity();
        o.setId(id);
        fill(o, request);
        mapper.update(o);
        return detail(id);
    }

    @Transactional
    public void delete(Long id) {
        detail(id);
        mapper.delete(id);
    }

    private void fill(Opportunity o, OpportunityRequest request) {
        o.setName(request.name());
        o.setCustomerId(request.customerId());
        o.setCustomer(request.customerName());
        o.setStage(request.stage());
        o.setAmount(request.amount());
        o.setProbability(request.probability());
        o.setOwnerId(request.ownerId());
        o.setOwner(request.ownerName());
        o.setExpectTime(request.expectTime());
    }

    private boolean match(String keyword, String... fields) {
        if (keyword == null || keyword.isBlank()) return true;
        for (String f : fields) {
            if (f != null && f.contains(keyword.trim())) return true;
        }
        return false;
    }
}
