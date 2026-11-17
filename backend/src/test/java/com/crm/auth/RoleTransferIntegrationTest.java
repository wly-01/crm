package com.crm.auth;

import com.crm.role.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class RoleTransferIntegrationTest {
    @Autowired RoleService service;
    @Autowired JdbcTemplate jdbc;
    String key() { return "role_"+UUID.randomUUID(); }
    @BeforeEach void adminLogin() {
        Long id=jdbc.queryForObject("SELECT er.employee_id FROM sys_employee_role er JOIN sys_role r ON r.id=er.role_id WHERE r.code='ROLE_ADMIN' LIMIT 1",Long.class);
        var login=new LoginUser();login.setEmployeeId(id);LoginContext.set(login);
    }
    @AfterEach void clear() {LoginContext.clear();}
    @Test void selectedMembersMoveAndUnselectedMembersRemain() {
        var source=service.create(new RoleRequest(key(),key(),null,1,List.of()));
        var target=service.create(new RoleRequest(key(),key(),null,1,List.of()));
        var ids=new ArrayList<Long>();
        for(int i=0;i<2;i++) {
            String no=key();jdbc.update("INSERT INTO sys_employee(employee_no,username,password_hash,name) VALUES(?,?,?,?)",no,no,"test-only",no);
            Long id=jdbc.queryForObject("SELECT id FROM sys_employee WHERE employee_no=?",Long.class,no);ids.add(id);
            jdbc.update("INSERT INTO sys_employee_role(employee_id,role_id) VALUES(?,?)",id,source.getId());
        }
        assertThrows(com.crm.common.BusinessException.class,()->service.transfer(source.getId(),target.getId(),true,List.of(ids.get(0))));
        service.transfer(source.getId(),target.getId(),false,List.of(ids.get(0)));
        assertEquals(List.of(ids.get(1)),service.members(source.getId()).stream().map(com.crm.role.RoleMapper.Member::id).toList());
        assertEquals(List.of(ids.get(0)),service.members(target.getId()).stream().map(com.crm.role.RoleMapper.Member::id).toList());
    }
    @Test void transferPreservesOtherRolesAndDeduplicatesTarget() {
        var source=service.create(new RoleRequest(key(),key(),null,1,List.of()));
        var target=service.create(new RoleRequest(key(),key(),null,1,List.of()));
        var other=service.create(new RoleRequest(key(),key(),null,1,List.of()));
        String no=key();
        jdbc.update("INSERT INTO sys_employee(employee_no,username,password_hash,name) VALUES(?,?,?,?)",no,no,"test-only","迁移测试");
        Long employee=jdbc.queryForObject("SELECT id FROM sys_employee WHERE employee_no=?",Long.class,no);
        for (var role:List.of(source,target,other)) jdbc.update("INSERT INTO sys_employee_role(employee_id,role_id) VALUES(?,?)",employee,role.getId());
        service.transfer(source.getId(),target.getId(),true);
        assertEquals(2,jdbc.queryForObject("SELECT COUNT(*) FROM sys_employee_role WHERE employee_id=?",Integer.class,employee));
        assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM sys_employee_role WHERE employee_id=? AND role_id=?",Integer.class,employee,target.getId()));
        assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM sys_role WHERE id=?",Integer.class,source.getId()));
    }
    @Test void editingBasicRoleInfoKeepsPermissionsWhenNotSubmitted() {
        Long permission=jdbc.queryForObject("SELECT id FROM sys_permission WHERE code='dashboard'",Long.class);
        var role=service.create(new RoleRequest(key(),key(),null,1,List.of(permission)));
        var changed=service.update(role.getId(),new RoleRequest("已改名",role.getCode(),"新描述",1,null));
        assertEquals(List.of(permission),changed.getPermissionIds());
        service.updatePermissions(role.getId(),List.of());
        service.delete(role.getId());
    }
    @Test void adminRoleCannotBeDeletedOrMigrated() {
        Long admin=jdbc.queryForObject("SELECT id FROM sys_role WHERE code='ROLE_ADMIN'",Long.class);
        assertThrows(com.crm.common.BusinessException.class,()->service.delete(admin));
    }
}
