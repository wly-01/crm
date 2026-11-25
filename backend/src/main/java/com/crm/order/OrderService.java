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
    private final ContractOrderService contractOrders;
    private final com.crm.approval.ContractApprovalService contractApproval;
    private final com.crm.approval.ContractApprovalMapper contractApprovalDb;
    private final com.crm.attachment.AttachmentMapper attachments;
    private final com.crm.auth.DataScope scope;
    private final com.crm.auth.BusinessAccess access;
    private final com.crm.account.AccountMapper accounts;
    private final com.crm.inventory.InventoryService inventory;
    private final com.crm.common.BusinessReferenceMapper references;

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
        inventory.opening(p.getId());
        return productDetail(p.getId());
    }

    @Transactional
    public Product updateProduct(Long id, ProductRequest request) {
        productDetail(id);
        var p = new Product();
        p.setId(id);
        fillProduct(p, request);
        inventory.setFromProduct(id,request.stock());
        mapper.updateProduct(p);
        return productDetail(id);
    }

    @Transactional
    public void deleteProduct(Long id) {
        productDetail(id);
        if(mapper.productOrderReferences(id)>0) throw new BusinessException("产品已用于套餐、订单或复购计划，请下架产品以保留历史记录");
        inventory.checkDelete(id);
        mapper.deleteProduct(id);
    }

    // ============ 产品分类 ============
    public List<ProductCategory> categories() {
        return mapper.findAllCategories();
    }

    public ProductCategory categoryDetail(Long id) {
        var c = mapper.findCategoryById(id);
        if (c == null) throw new BusinessException("产品分类不存在");
        return c;
    }

    @Transactional
    public ProductCategory createCategory(ProductCategoryRequest request) {
        mapper.lockCategories();
        if (request.name() == null || request.name().isBlank()) {
            throw new BusinessException("分类名称不能为空");
        }
        var c = new ProductCategory();
        fillCategory(c, request);
        checkCategoryCode(c);
        mapper.insertCategory(c);
        reorderCategory(c,request.sortOrder());
        return categoryDetail(c.getId());
    }

    @Transactional
    public ProductCategory updateCategory(Long id, ProductCategoryRequest request) {
        mapper.lockCategories();
        var old=categoryDetail(id);
        var c = new ProductCategory();
        c.setId(id);
        fillCategory(c, request);
        checkCategoryCode(c);
        if (!java.util.Objects.equals(old.getCode(),c.getCode()) && mapper.findAllCategories().stream().anyMatch(x->old.getCode()!=null && old.getCode().equals(x.getParentCode())))
            throw new BusinessException("有下级分类时不能修改分类编码");
        mapper.updateCategory(c);
        mapper.renameCategory(old.getName(),c.getName());
        reorderCategory(c,request.sortOrder()==null ? old.getSortOrder() : request.sortOrder());
        if(!java.util.Objects.equals(old.getParentCode(),c.getParentCode())) normalizeCategory(old.getParentCode());
        return categoryDetail(id);
    }

    @Transactional
    public void deleteCategory(Long id) {
        mapper.lockCategories();
        var c = categoryDetail(id);
        if (mapper.findAllCategories().stream().anyMatch(x->c.getCode()!=null && c.getCode().equals(x.getParentCode()))) throw new BusinessException("请先删除下级分类");
        if (mapper.countProductByCategory(c.getName()) > 0) {
            throw new BusinessException("该分类下已有产品，不能删除");
        }
        mapper.deleteCategory(id);
        normalizeCategory(c.getParentCode());
    }

    private void fillCategory(ProductCategory c, ProductCategoryRequest request) {
        c.setName(request.name().trim());
        c.setCode(emptyToNull(request.code()));
        c.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
        c.setStatus(request.status() == null || request.status().isBlank() ? "启用" : request.status());
        c.setRemark(emptyToNull(request.remark()));
        c.setParentCode(emptyToNull(request.parentCode()));
        c.setAttributes(request.attributes()==null ? "[]" : request.attributes().toString());
        ProductAttributes.template(request.attributes());
        var all=mapper.findAllCategories();
        if (all.stream().anyMatch(x->!x.getId().equals(c.getId()) && x.getName().equals(c.getName())))
            throw new BusinessException("分类名称已存在");
        if(c.getParentCode()!=null) {
            var parent=all.stream().filter(x->c.getParentCode().equals(x.getCode())).findFirst().orElseThrow(()->new BusinessException("上级分类不存在"));
            if(parent.getParentCode()!=null || parent.getId().equals(c.getId()) || all.stream().anyMatch(x->c.getCode()!=null && c.getCode().equals(x.getParentCode())))
                throw new BusinessException("仅支持两级分类，不能将自身或有下级的分类设为二级");
        }
    }

    // ============ 产品单位 ============
    public List<ProductUnit> units() {
        return mapper.findAllUnits();
    }

    public ProductUnit unitDetail(Long id) {
        var u = mapper.findUnitById(id);
        if (u == null) throw new BusinessException("产品单位不存在");
        return u;
    }

    @Transactional
    public ProductUnit createUnit(ProductUnitRequest request) {
        mapper.lockUnits();
        if (request.name() == null || request.name().isBlank()) {
            throw new BusinessException("单位名称不能为空");
        }
        var u = new ProductUnit();
        fillUnit(u, request);
        checkUnitCode(u);
        mapper.insertUnit(u);
        reorderUnit(u,request.sortOrder());
        return unitDetail(u.getId());
    }

    @Transactional
    public ProductUnit updateUnit(Long id, ProductUnitRequest request) {
        mapper.lockUnits();
        var old=unitDetail(id);
        var u = new ProductUnit();
        u.setId(id);
        fillUnit(u, request);
        checkUnitCode(u);
        mapper.updateUnit(u);
        mapper.renameUnit(old.getName(),u.getName());
        reorderUnit(u,request.sortOrder()==null ? old.getSortOrder() : request.sortOrder());
        return unitDetail(id);
    }

    @Transactional
    public void deleteUnit(Long id) {
        mapper.lockUnits();
        var u = unitDetail(id);
        if (mapper.countProductByUnit(u.getName()) > 0) {
            throw new BusinessException("该单位已被产品使用，不能删除");
        }
        mapper.deleteUnit(id);
        int order=1;
        for (var item:mapper.findAllUnits()) { item.setSortOrder(order++); mapper.updateUnit(item); }
    }

    private void fillUnit(ProductUnit u, ProductUnitRequest request) {
        u.setName(request.name().trim());
        u.setCode(emptyToNull(request.code()));
        u.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
        u.setStatus(request.status() == null || request.status().isBlank() ? "启用" : request.status());
        u.setRemark(emptyToNull(request.remark()));
    }

    // ============ 合同 ============
    private void checkCategoryCode(ProductCategory category) {
        if (category.getCode()!=null && mapper.findAllCategories().stream().anyMatch(item ->
                !item.getId().equals(category.getId()) && category.getCode().equalsIgnoreCase(item.getCode())))
            throw new BusinessException("分类编码已存在");
    }
    private void checkUnitCode(ProductUnit unit) {
        if (unit.getCode()!=null && mapper.findAllUnits().stream().anyMatch(item ->
                !item.getId().equals(unit.getId()) && unit.getCode().equalsIgnoreCase(item.getCode())))
            throw new BusinessException("单位编码已存在");
    }
    private void reorderCategory(ProductCategory changed,Integer position) {
        var items=new java.util.ArrayList<>(mapper.findAllCategories());
        items.removeIf(item->item.getId().equals(changed.getId()) || !java.util.Objects.equals(item.getParentCode(),changed.getParentCode()));
        int index=position==null ? items.size() : Math.max(0,Math.min(position-1,items.size()));
        items.add(index,changed);
        for (int i=0;i<items.size();i++) { items.get(i).setSortOrder(i+1); mapper.updateCategory(items.get(i)); }
    }
    private void normalizeCategory(String parentCode) {
        int order=1;
        for(var item:mapper.findAllCategories()) if(java.util.Objects.equals(parentCode,item.getParentCode())) {
            item.setSortOrder(order++);mapper.updateCategory(item);
        }
    }
    private void reorderUnit(ProductUnit changed,Integer position) {
        var items=new java.util.ArrayList<>(mapper.findAllUnits());
        items.removeIf(item->item.getId().equals(changed.getId()));
        int index=position==null ? items.size() : Math.max(0,Math.min(position-1,items.size()));
        items.add(index,changed);
        for (int i=0;i<items.size();i++) { items.get(i).setSortOrder(i+1); mapper.updateUnit(items.get(i)); }
    }

    public List<Contract> contracts(String keyword, String status) {
        return mapper.findAllContracts().stream().filter(c->scope.readOrder(c.getOwnerId()))
                .peek(c->c.setApprovalStatus(contractApproval.state(c.getId())))
                .filter(c -> match(keyword, c.getNo(), c.getCustomer()))
                .filter(c -> status == null || status.isBlank() || status.equals(c.getStatus()))
                .toList();
    }

    public Contract contractDetail(Long id) {
        var c = mapper.findContractById(id);
        if (c == null || !scope.readOrder(c.getOwnerId())) throw new BusinessException("合同不存在或超出数据权限范围");
        c.setApprovalStatus(contractApproval.state(id));
        return c;
    }

    @Transactional
    public Contract createContract(ContractRequest request) {
        if (request.no() == null || request.no().isBlank()) {
            throw new BusinessException("合同编号不能为空");
        }
        var c = new Contract();
        fillContract(c, request);
        if(c.getSignDate()==null)c.setSignDate(java.time.LocalDate.now().toString());
        c.setStatus("待签署");
        mapper.insertContract(c);
        contractApproval.created(c.getId());
        return contractDetail(c.getId());
    }

    @Transactional
    public Contract updateContract(Long id, ContractRequest request) {
        if(attachments.lockContract(id)==null)throw new BusinessException("合同不存在");
        var approvalBefore=contractApprovalDb.contract(id);
        var old=contractDetail(id);if(!scope.writeOrder(old.getOwnerId()))throw new BusinessException("没有该合同的维护权限");
        var c = new Contract();
        c.setId(id);c.setOwnerId(old.getOwnerId());
        fillContract(c, request);
        if(contractOrders.references(id)>0 && (!java.util.Objects.equals(old.getCustomerId(),c.getCustomerId()) || !java.util.Objects.equals(old.getNo(),c.getNo())))
            throw new BusinessException("合同已有订单关联或关联历史，不能更换客户或合同编号");
        if("执行中".equals(c.getStatus())){contractApproval.requireApproved(id);if(c.getSignDate()==null)throw new BusinessException("执行合同请填写签署日期");}
        mapper.updateContract(c);
        contractApproval.updated(id,approvalBefore);
        return contractDetail(id);
    }

    @Transactional
    public void deleteContract(Long id) {
        if(attachments.lockContract(id)==null)throw new BusinessException("合同不存在");
        var contract=contractDetail(id);if(!scope.writeOrder(contract.getOwnerId()))throw new BusinessException("没有该合同的维护权限");
        if(contractOrders.references(id)>0)throw new BusinessException("合同已有订单关联或关联历史，请终止合同并保留档案");
        if(attachments.count("CONTRACT",id)>0)throw new BusinessException("合同已有附件或附件操作记录，请终止合同并保留档案");
        if (references.paymentCount(contract.getNo()) > 0) throw new BusinessException("合同已有回款记录，不能删除");
        contractApproval.checkDelete(id);
        mapper.deleteContract(id);
    }

    // ============ 回款 ============
    public List<Payment> payments(String keyword, String status) {
        return mapper.findAllPayments().stream().filter(p->canReadLegacy(p.getContractNo()))
                .filter(p -> match(keyword, p.getContractNo(), p.getCustomer()))
                .filter(p -> status == null || status.isBlank() || status.equals(p.getStatus()))
                .toList();
    }

    public Payment paymentDetail(Long id) {
        var p = mapper.findPaymentById(id);
        if (p == null || !canReadLegacy(p.getContractNo())) throw new BusinessException("回款记录不存在或超出数据权限范围");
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
        accounts.lockLegacy(id);
        if(accounts.legacyHistory(id)>0) throw new BusinessException("历史回款已关联订单，请在订单账务中保留凭证处理，不可修改");
        paymentDetail(id);
        var p = new Payment();
        p.setId(id);
        fillPayment(p, request);
        mapper.updatePayment(p);
        return paymentDetail(id);
    }

    @Transactional
    public void deletePayment(Long id) {
        accounts.lockLegacy(id);
        if(accounts.legacyHistory(id)>0) throw new BusinessException("历史回款已关联订单，不可删除");
        paymentDetail(id);
        mapper.deletePayment(id);
    }

    private void fillProduct(Product p, ProductRequest request) {
        p.setName(request.name());
        p.setCategory(emptyToNull(request.category()));
        p.setCode(emptyToNull(request.code()));
        p.setPrice(request.price());
        p.setStock(request.stock());
        p.setSpec(request.spec()); p.setBrand(request.brand()); p.setMaterial(request.material());
        p.setColor(request.color()); p.setSource(request.source()); p.setSortOrder(request.sortOrder()); p.setRemark(request.remark());
        p.setAttributes(request.attributes()==null ? null : request.attributes().toString());
        p.setPackings(request.packings()==null ? null : request.packings().toString());
        var category=mapper.findAllCategories().stream().filter(x->x.getName().equals(request.category())).findFirst().orElse(null);
        if(category!=null) ProductAttributes.values(category.getAttributes(),request.attributes());
        ProductAttributes.packings(request.packings());
        p.setUnit(emptyToNull(request.unit()));
        p.setStatus(request.status() == null || request.status().isBlank() ? "在售" : request.status());
    }

    private void fillContract(Contract c, ContractRequest request) {
        c.setNo(request.no());
        c.setCustomerId(request.customerId());
        c.setCustomer(request.customerName());
        if (request.customerId() != null) {
            String name=references.customerName(request.customerId());
            if (name==null) throw new BusinessException("客户不存在");
            c.setCustomer(name);
        }
        c.setAmount(request.amount());
        c.setStatus(request.status() == null || request.status().isBlank() ? "待签署" : request.status());
        c.setSignDate(emptyToNull(request.signDate()));
        Long owner=request.ownerId()==null?(c.getOwnerId()==null?access.employeeId():c.getOwnerId()):request.ownerId();
        if(!scope.writeOrder(owner))throw new BusinessException("合同负责人超出数据权限范围");
        if(request.customerId()!=null)scope.requireCustomer(request.customerId(),false);
        c.setOwnerId(owner);
        c.setOwner(request.ownerName()==null || request.ownerName().isBlank()?references.employeeName(owner):request.ownerName().trim());
    }

    private boolean canReadLegacy(String contractNo){return mapper.findAllContracts().stream().anyMatch(c->java.util.Objects.equals(c.getNo(),contractNo) && scope.readOrder(c.getOwnerId()));}

    private void fillPayment(Payment p, PaymentRequest request) {
        if (references.contractCount(request.contractNo()) == 0) throw new BusinessException("合同不存在");
        if (request.total() == null || request.received() == null || request.total().signum() < 0
                || request.received().signum() < 0 || request.received().compareTo(request.total()) > 0)
            throw new BusinessException("回款金额须非负，且已收不能超过应收");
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
