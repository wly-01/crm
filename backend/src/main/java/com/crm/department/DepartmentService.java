package com.crm.department;

import com.crm.common.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DepartmentService {
    private final DepartmentMapper mapper;
    public DepartmentMapper.ManagerInfo managerInfo(Long departmentId) {
        var department=detail(departmentId);
        if (department.getManagerId()==null) throw new BusinessException("该负责人尚未关联员工，请编辑部门选择负责人");
        return mapper.managerInfo(department.getManagerId());
    }

    public List<Department> tree() {
        var departments = mapper.findAll();
        var byId = new LinkedHashMap<Long, Department>();
        departments.forEach(department -> byId.put(department.getId(), department));
        var roots = new ArrayList<Department>();
        for (var department : departments) {
            if (department.getParentId() == null) {
                roots.add(department);
            } else {
                byId.get(department.getParentId()).getChildren().add(department);
            }
        }
        return roots;
    }

    public List<Department> tree(String keyword) {
        var roots = tree();
        if (keyword == null || keyword.isBlank()) return roots;
        return filter(roots, keyword.trim());
    }

    // 搜索子部门时保留上级路径；匹配到部门时保留其完整下级。
    private List<Department> filter(List<Department> departments, String keyword) {
        var result = new ArrayList<Department>();
        for (var department : departments) {
            if (department.getName().contains(keyword)) {
                result.add(department);
            } else {
                department.setChildren(filter(department.getChildren(), keyword));
                if (!department.getChildren().isEmpty()) result.add(department);
            }
        }
        return result;
    }

    public Department detail(Long id) {
        var department = mapper.findById(id);
        if (department == null) throw new BusinessException("部门不存在");
        return department;
    }

    @Transactional
    public Department create(DepartmentRequest request) {
        var department = new Department();
        fill(department, request);
        checkParent(null, department.getParentId());
        department.setCode("DEPT_" + UUID.randomUUID().toString().replace("-", ""));
        mapper.insert(department);
        return detail(department.getId());
    }

    @Transactional
    public Department update(Long id, DepartmentRequest request) {
        mapper.lockDepartments();
        var department = detail(id);
        fill(department, request);
        checkParent(id, department.getParentId());
        mapper.update(department);
        return detail(id);
    }

    @Transactional
    public void delete(Long id) {
        detail(id);
        if (mapper.countChildren(id) > 0) throw new BusinessException("请先转移或删除下级部门");
        if (mapper.countEmployees(id) > 0) throw new BusinessException("请先转移部门中的员工");
        mapper.delete(id);
    }

    private void checkParent(Long id, Long parentId) {
        while (parentId != null) {
            if (parentId.equals(id)) throw new BusinessException("上级部门不能是自身或下级部门");
            parentId = detail(parentId).getParentId();
        }
    }

    private void fill(Department department, DepartmentRequest request) {
        department.setParentId(Long.valueOf(0).equals(request.parentId()) ? null : request.parentId());
        department.setName(request.name().trim());
        department.setManager(request.manager());
        department.setManagerId(request.managerId());
        if (request.managerId()!=null) {
            var manager=mapper.managerInfo(request.managerId());
            if (manager==null) throw new BusinessException("负责人不存在");
            department.setManager(manager.name());
        }
    }
}
