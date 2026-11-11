package com.crm.customer;

import com.crm.common.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ContactService {
    private final ContactMapper mapper;

    public List<Contact> list(String keyword) {
        var list = mapper.findAll();
        if (keyword == null || keyword.isBlank()) return list;
        return list.stream().filter(c ->
                (c.getName() != null && c.getName().contains(keyword.trim()))
                        || (c.getCustomer() != null && c.getCustomer().contains(keyword.trim())))
                .toList();
    }

    @Transactional
    public Contact create(ContactRequest request) {
        if (request.name() == null || request.name().isBlank()) {
            throw new BusinessException("联系人姓名不能为空");
        }
        var contact = new Contact();
        contact.setCustomerId(request.customerId());
        contact.setCustomer(request.customerId() == null ? null : mapper.findCustomerName(request.customerId()));
        contact.setName(request.name());
        contact.setPosition(emptyToNull(request.position()));
        contact.setPhone(emptyToNull(request.phone()));
        contact.setEmail(emptyToNull(request.email()));
        contact.setIsMain(request.isMain() == null ? 0 : request.isMain());
        mapper.insert(contact);
        return contact;
    }

    @Transactional
    public Contact update(Long id, ContactRequest request) {
        if (mapper.exists(id) == null) throw new BusinessException("联系人不存在");
        var contact = new Contact();
        contact.setId(id);
        contact.setCustomerId(request.customerId());
        contact.setCustomer(request.customerId() == null ? null : mapper.findCustomerName(request.customerId()));
        contact.setName(request.name());
        contact.setPosition(emptyToNull(request.position()));
        contact.setPhone(emptyToNull(request.phone()));
        contact.setEmail(emptyToNull(request.email()));
        contact.setIsMain(request.isMain() == null ? 0 : request.isMain());
        mapper.update(contact);
        return contact;
    }

    @Transactional
    public void delete(Long id) {
        if (mapper.exists(id) == null) throw new BusinessException("联系人不存在");
        mapper.delete(id);
    }

    private String emptyToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
