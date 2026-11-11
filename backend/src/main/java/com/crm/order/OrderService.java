package com.crm.order;

import com.crm.common.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderService {
    private final OrderMapper mapper;

    // ============ 产品 ============
    public List<Product> products(String keyword, String category) {
        return mapper.findAllProducts().stream()
                .filter(p -> match(keyword, p.getName(), p.getCode()))
                .filter(p -> category == null || category.isBlank() || category.equals(p.getCategory()))
                .toList();
    }

    public Product productDetail(Long id) {
        var p = mapper.findProductById(id);
        if (p == null) throw new BusinessException("产品不存在");
        return p;
    }

    @Transactional
    public Product createProduct(ProductRequest request) {
        if (request.name() == null || request.name().isBlank()) {
            throw new BusinessException("产品名称不能为空");
        }
        var p = new Product();
        fillProduct(p, request);
        mapper.insertProduct(p);
        return productDetail(p.getId());
    }

    @Transactional
    public Product updateProduct(Long id, ProductRequest request) {
        productDetail(id);
        var p = new Product();
        p.setId(id);
        fillProduct(p, request);
        mapper.updateProduct(p);
        return productDetail(id);
    }

    @Transactional
    public void deleteProduct(Long id) {
        productDetail(id);
        mapper.deleteProduct(id);
    }

    // ============ 合同 ============
    public List<Contract> contracts(String keyword, String status) {
        return mapper.findAllContracts().stream()
                .filter(c -> match(keyword, c.getNo(), c.getCustomer()))
                .filter(c -> status == null || status.isBlank() || status.equals(c.getStatus()))
                .toList();
    }

    public Contract contractDetail(Long id) {
        var c = mapper.findContractById(id);
        if (c == null) throw new BusinessException("合同不存在");
        return c;
    }

    @Transactional
    public Contract createContract(ContractRequest request) {
        if (request.no() == null || request.no().isBlank()) {
            throw new BusinessException("合同编号不能为空");
        }
        var c = new Contract();
        fillContract(c, request);
        mapper.insertContract(c);
        return contractDetail(c.getId());
    }

    @Transactional
    public Contract updateContract(Long id, ContractRequest request) {
        contractDetail(id);
        var c = new Contract();
        c.setId(id);
        fillContract(c, request);
        mapper.updateContract(c);
        return contractDetail(id);
    }

    @Transactional
    public void deleteContract(Long id) {
        contractDetail(id);
        mapper.deleteContract(id);
    }

    // ============ 回款 ============
    public List<Payment> payments(String keyword, String status) {
        return mapper.findAllPayments().stream()
                .filter(p -> match(keyword, p.getContractNo(), p.getCustomer()))
                .filter(p -> status == null || status.isBlank() || status.equals(p.getStatus()))
                .toList();
    }

    public Payment paymentDetail(Long id) {
        var p = mapper.findPaymentById(id);
        if (p == null) throw new BusinessException("回款记录不存在");
        return p;
    }

    @Transactional
    public Payment createPayment(PaymentRequest request) {
        if (request.contractNo() == null || request.contractNo().isBlank()) {
            throw new BusinessException("合同编号不能为空");
        }
        var p = new Payment();
        fillPayment(p, request);
        mapper.insertPayment(p);
        return paymentDetail(p.getId());
    }

    @Transactional
    public Payment updatePayment(Long id, PaymentRequest request) {
        paymentDetail(id);
        var p = new Payment();
        p.setId(id);
        fillPayment(p, request);
        mapper.updatePayment(p);
        return paymentDetail(id);
    }

    @Transactional
    public void deletePayment(Long id) {
        paymentDetail(id);
        mapper.deletePayment(id);
    }

    private void fillProduct(Product p, ProductRequest request) {
        p.setName(request.name());
        p.setCategory(emptyToNull(request.category()));
        p.setCode(emptyToNull(request.code()));
        p.setPrice(request.price());
        p.setUnit(emptyToNull(request.unit()));
        p.setStatus(request.status() == null || request.status().isBlank() ? "在售" : request.status());
    }

    private void fillContract(Contract c, ContractRequest request) {
        c.setNo(request.no());
        c.setCustomerId(request.customerId());
        c.setCustomer(request.customerName());
        c.setAmount(request.amount());
        c.setStatus(request.status() == null || request.status().isBlank() ? "待签署" : request.status());
        c.setSignDate(emptyToNull(request.signDate()));
        c.setOwnerId(request.ownerId());
        c.setOwner(request.ownerName());
    }

    private void fillPayment(Payment p, PaymentRequest request) {
        p.setContractNo(request.contractNo());
        p.setCustomer(request.customerName());
        p.setTotal(request.total());
        p.setReceived(request.received());
        p.setStatus(request.status() == null || request.status().isBlank() ? "待回款" : request.status());
        p.setDueDate(emptyToNull(request.dueDate()));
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
