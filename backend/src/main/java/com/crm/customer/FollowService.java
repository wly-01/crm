package com.crm.customer;

import com.crm.auth.LoginContext;
import com.crm.common.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FollowService {
    private final FollowMapper mapper;
    private final com.crm.auth.DataScope scope;
    private final CustomerMapper customerMapper;

    public List<Follow> list(String keyword) {
        var list = mapper.findAll().stream().filter(f->scope.customerVisible(f.getCustomerId())).toList();
        if (keyword == null || keyword.isBlank()) return list;
        return list.stream().filter(f ->
                (f.getContent() != null && f.getContent().contains(keyword.trim()))
                        || (f.getCustomer() != null && f.getCustomer().contains(keyword.trim())))
                .toList();
    }

    @Transactional
    public Follow create(FollowRequest request) {
        if (request.content() == null || request.content().isBlank()) {
            throw new BusinessException("跟进内容不能为空");
        }
        scope.requireCustomer(request.customerId(),true);
        var follow = new Follow();
        follow.setCustomerId(request.customerId());
        follow.setCustomer(request.customerId() == null ? null : customerMapper.findById(request.customerId()) == null ? null : customerMapper.findById(request.customerId()).getName());
        follow.setMethod(emptyToNull(request.method()));
        follow.setContent(request.content());
        var login = LoginContext.get();
        follow.setOwner(login == null ? null : login.getName());
        mapper.insert(follow);
        // 更新客户最近跟进时间
        if (request.customerId() != null) {
            customerMapper.touchFollow(request.customerId());
        }
        return follow;
    }

    private String emptyToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
