package com.crm.auth;

import com.crm.common.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Objects;

@Component
@RequiredArgsConstructor
public class BusinessAccess {
    private final AuthMapper mapper;
    private final DataScopeMapper scope;
    public Long employeeId() { return LoginContext.get().getEmployeeId(); }
    public List<String> roles() { return mapper.findRolesByEmployeeId(employeeId()); }
    public List<String> roleCodes() { return LoginContext.get().isHandoverOnly() ? List.of() : mapper.findRoleCodesByEmployeeId(employeeId()); }
    public boolean admin() { return roleCodes().contains("ROLE_ADMIN"); }
    public boolean enterpriseOwner() { return roleCodes().contains("ROLE_ENTERPRISE_OWNER"); }
    public boolean warehouse() { return roleCodes().contains("ROLE_WAREHOUSE"); }
    public boolean afterSales() { return roleCodes().contains("ROLE_AFTER_SALES"); }
    public boolean director() { return roleCodes().contains("ROLE_SALES_DIRECTOR"); }
    public boolean sales() { return roleCodes().stream().anyMatch(r->List.of("ROLE_SALESPERSON","ROLE_SALES_MANAGER","ROLE_SALES_DIRECTOR","ROLE_SALES").contains(r)); }
    public boolean canCreateLead() { return admin() || roleCodes().contains("ROLE_OPERATOR"); }
    public boolean canAssignPool() { return admin() || roleCodes().contains("ROLE_OPERATOR"); }
    public boolean operator() { return admin() || director() || roleCodes().contains("ROLE_OPERATOR") || roleCodes().contains("ROLE_SALES_MANAGER"); }
    public boolean canReadLead(Long ownerId) { return admin() || enterpriseOwner() || director() || !roleCodes().contains("ROLE_SALES_MANAGER") && roleCodes().contains("ROLE_OPERATOR") || ownerId!=null && (Objects.equals(ownerId,employeeId()) || roleCodes().contains("ROLE_SALES_MANAGER") && scope.managedEmployees(employeeId()).contains(ownerId)); }
    public void requireOperator() {
        if (!operator()) throw new BusinessException("仅运营人员、销售管理人员或系统管理员可管理线索；线索池分配由运营负责");
    }
    public void checkLead(Long ownerId) {
        if (!canReadLead(ownerId)) throw new BusinessException("只能查看分配给自己的线索");
    }
    public boolean allowed(String path, String method) {
        // 登录后的导航也需要菜单元数据；读取菜单树不等于获得管理权限。
        if (path.equals("/api/permissions/tree") && method.equals("GET")) return true;
        if (path.startsWith("/api/permissions") && !method.equals("GET")) return admin();
        if (LoginContext.get().isHandoverOnly()) return
            method.equals("GET") && List.of("/api/auth/info","/api/leads","/api/leads/handover-targets").contains(path)
            || method.equals("POST") && List.of("/api/auth/logout","/api/leads/handover").contains(path);
        if(path.startsWith("/api/assistant/")) return admin() || mapper.findPermissionCodesByEmployeeId(employeeId()).contains("assistant");
        if(path.startsWith("/api/fulfillment")) return admin() || enterpriseOwner() && method.equals("GET") || warehouse() || roleCodes().stream().anyMatch(r->List.of("ROLE_PRODUCT_ADMIN","ROLE_ORDER_SPECIALIST").contains(r));
        if(path.startsWith("/api/after-sales")) return admin() || afterSales() || enterpriseOwner() && method.equals("GET");
        // Dedicated operational roles use narrow endpoints, not sales/finance mutation APIs.
        boolean established=roleCodes().stream().anyMatch(r->List.of("ROLE_ADMIN","ROLE_OPERATOR","ROLE_SALESPERSON","ROLE_SALES_MANAGER","ROLE_SALES_DIRECTOR","ROLE_FINANCE","ROLE_PRODUCT_ADMIN","ROLE_ORDER_SPECIALIST").contains(r));
        if(!established && !enterpriseOwner() && (warehouse() || afterSales())) return path.startsWith("/api/auth/") || path.startsWith("/api/todos") && method.equals("GET");
        if(!established && enterpriseOwner() && !method.equals("GET")) return path.startsWith("/api/auth/") || path.matches("/api/approvals/[0-9]+/approve") || path.matches("/api/contract-approvals/[0-9]+/review") || path.matches("/api/quotations/[0-9]+/(review|transfer)");
        if(path.startsWith("/api/credit/customers")) return allowed("/api/customers","GET") || allowed("/api/sales-orders","GET");
        if(path.equals("/api/leads") && method.equals("POST")) return canCreateLead();
        if(path.equals("/api/leads/pool/assign") && method.equals("POST")) return canAssignPool();
        if(path.startsWith("/api/targets") && !method.equals("GET")) return admin() || director() || roleCodes().contains("ROLE_SALES_MANAGER");
        if(path.startsWith("/api/inventory-adjustments")) return admin() || director() || roleCodes().contains("ROLE_PRODUCT_ADMIN");
        if(path.startsWith("/api/inventory")) return admin() || (method.equals("GET") ? roleCodes().stream().anyMatch(r->List.of("ROLE_PRODUCT_ADMIN","ROLE_ORDER_SPECIALIST","ROLE_SALES_MANAGER","ROLE_SALES_DIRECTOR","ROLE_SALESPERSON").contains(r)):roleCodes().contains("ROLE_PRODUCT_ADMIN"));
        if(path.startsWith("/api/payments") && !method.equals("GET")) return admin() || roleCodes().contains("ROLE_FINANCE");
        if(path.startsWith("/api/analytics/")) {
            String kind=path.split("/")[3];
            return admin() || mapper.findPermissionCodesByEmployeeId(employeeId()).contains("data:"+kind);
        }
        String module = switch(path.split("/")[2]) {
            case "products", "product-categories", "product-units" -> "product";
            case "leads" -> "clue";
            case "targets" -> "target";
            case "todos" -> "todo";
            case "dashboard" -> "dashboard";
            case "analytics" -> "data";
            case "customers", "contacts", "follows" -> "customer";
            case "credit" -> path.startsWith("/api/credit/orders/") ? "order" : "customer";
            case "quotations", "contracts", "payments", "pricing", "sales-orders", "attachments" -> "order";
            case "employees", "departments", "roles", "permissions" -> "setting";
            case "approvals", "contract-approvals" -> "approval";
            default -> null;
        };
        if (module == null || admin()) return true;
        if (module.equals("product")) {
            if (!method.equals("GET")) return roleCodes().contains("ROLE_PRODUCT_ADMIN");
            if (roleCodes().contains("ROLE_SALESPERSON") || roleCodes().contains("ROLE_PRODUCT_ADMIN")) return true;
        }
        return mapper.findPermissionCodesByEmployeeId(employeeId()).stream()
                .anyMatch(code -> code.equals(module) || code.startsWith(module + ":"));
    }
}
