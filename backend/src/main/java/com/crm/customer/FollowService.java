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
    private final com.crm.auth.BusinessAccess access;
    private boolean readable(Follow f){if(f.getCustomerId()!=null)return scope.customerVisible(f.getCustomerId());var l=mapper.lead(f.getLeadId());return l!=null&&access.canReadLead(number(l.get("owner_id")));}
    private Long number(Object v){return v==null?null:((Number)v).longValue();}
    public List<Follow> forLead(Long lead){var l=mapper.lead(lead);if(l==null||!access.canReadLead(number(l.get("owner_id"))))throw new BusinessException("线索不存在或无查看权限");return mapper.findAll().stream().filter(f->lead.equals(f.getLeadId())).filter(this::readable).toList();}
    public List<java.util.Map<String,Object>> plans(){return mapper.plans().stream().filter(p->{Long owner=number(p.get("current_owner"));return p.get("customer_id")==null?number(p.get("lead_pool"))!=null&&number(p.get("lead_pool"))==0&&!"已转化".equals(p.get("lead_status"))&&access.canReadLead(owner):number(p.get("customer_pool"))!=null&&number(p.get("customer_pool"))==0&&scope.readCustomer(owner);}).toList();}

    public List<Follow> list(String keyword) {
        var list = mapper.findAll().stream().filter(this::readable).toList();
        if (keyword == null || keyword.isBlank()) return list;
        return list.stream().filter(f ->
                (f.getContent() != null && f.getContent().contains(keyword.trim()))
                        || (f.getCustomer() != null && f.getCustomer().contains(keyword.trim())) || (f.getLead()!=null&&f.getLead().contains(keyword.trim())))
                .toList();
    }

    @Transactional
    public Follow create(FollowRequest request) {
        if (request.content() == null || request.content().isBlank()) {
            throw new BusinessException("跟进内容不能为空");
        }
        if(request.content().length()>2000)throw new BusinessException("沟通内容最多2000字");
        if((request.customerId()==null)==(request.leadId()==null))throw new BusinessException("请选择一个关联客户或线索");
        if(!List.of("电话沟通","微信沟通","上门拜访","线上会议","邮件沟通","电话","微信","拜访","邮件").contains(request.method()==null?"":request.method()))throw new BusinessException("请选择跟进方式");
        if(request.contactPerson()!=null&&request.contactPerson().length()>100)throw new BusinessException("对接人最多100字");
        var now=java.time.LocalDateTime.now();var time=request.followTime()==null?now:request.followTime();
        if(time.isAfter(now.plusMinutes(1)))throw new BusinessException("跟进时间不能晚于当前时间");
        String result=request.result()==null?"持续跟进":request.result();
        if(!List.of("持续跟进","有意向","暂无意向","已成交","结束跟进").contains(result))throw new BusinessException("请选择有效的跟进结果");
        if(request.nextContactAt()!=null&&(!request.nextContactAt().isAfter(now)||!request.nextContactAt().isAfter(time)))throw new BusinessException("下次跟进时间必须晚于当前时间和本次跟进时间");
        if("结束跟进".equals(result)&&request.nextContactAt()!=null)throw new BusinessException("结束跟进时不能同时设置下次跟进日期");
        Long targetOwner;
        if(request.leadId()!=null){var l=mapper.lockLead(request.leadId());if(l==null||!access.canReadLead(number(l.get("owner_id")))||!access.operator()&&!access.sales()||number(l.get("in_pool"))!=0||"已转化".equals(l.get("status")))throw new BusinessException("线索不可跟进，请先领取线索或在转化后的客户中跟进");targetOwner=number(l.get("owner_id"));}
        else{scope.requireCustomer(request.customerId(),true);targetOwner=customerMapper.findById(request.customerId()).getOwnerId();}
        if(request.nextContactAt()!=null&&(targetOwner==null||mapper.employeeName(targetOwner)==null))throw new BusinessException("关联目标需要有正常在职负责人才能生成跟进计划");
        var follow = new Follow();
        follow.setCustomerId(request.customerId());
        follow.setCustomer(request.customerId() == null ? null : customerMapper.findById(request.customerId()) == null ? null : customerMapper.findById(request.customerId()).getName());
        follow.setMethod(emptyToNull(request.method()));
        follow.setContent(request.content());
        follow.setLeadId(request.leadId());follow.setContactPerson(emptyToNull(request.contactPerson()));follow.setFollowTime(time);follow.setResult(result);follow.setNextContactAt(request.nextContactAt());follow.setOwnerId(access.employeeId());
        follow.setOwner(mapper.employeeName(access.employeeId()));
        mapper.completePlans(request.customerId(),request.leadId(),time);
        mapper.insert(follow);
        if(request.nextContactAt()!=null)mapper.plan(follow.getId(),targetOwner,request.nextContactAt());
        // 更新客户最近跟进时间
        if (request.customerId() != null) {
            mapper.touchCustomer(request.customerId());
        }
        if(request.leadId()!=null)mapper.touchLead(request.leadId(),time);
        return follow;
    }

    private String emptyToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
