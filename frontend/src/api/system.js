import request from '@/utils/request'

// ========== 员工管理 ==========
export function listEmployees(params) {
  return request({ url: '/employees/page', method: 'get', params })
}

export function getEmployee(id) {
  return request({ url: `/employees/${id}`, method: 'get' })
}

export function createEmployee(data) {
  return request({ url: '/employees', method: 'post', data })
}

export function updateEmployee(id, data) {
  return request({ url: `/employees/${id}`, method: 'put', data })
}

export function deleteEmployee(id) {
  return request({ url: `/employees/${id}`, method: 'delete' })
}

// ========== 角色管理 ==========
export function listRoles() {
  return request({ url: '/roles', method: 'get' })
}

export function getRole(id) {
  return request({ url: `/roles/${id}`, method: 'get' })
}

export function createRole(data) {
  return request({ url: '/roles', method: 'post', data })
}

export function updateRole(id, data) {
  return request({ url: `/roles/${id}`, method: 'put', data })
}

// 仅更新角色权限
export function updateRolePermissions(id, permissionIds) {
  return request({ url: `/roles/${id}/permissions`, method: 'put', data: { permissionIds } })
}

export function deleteRole(id) {
  return request({ url: `/roles/${id}`, method: 'delete' })
}

// ========== 权限 ==========
export function getPermissionTree() {
  return request({ url: '/permissions/tree', method: 'get' })
}

export function createPermission(data) {
  return request({ url: '/permissions', method: 'post', data })
}

export function deletePermission(id) {
  return request({ url: `/permissions/${id}`, method: 'delete' })
}

// ========== 菜单管理 ==========
export function updateMenu(id, data) {
  return request({ url: `/roles/menus/${id}`, method: 'put', data })
}

// ========== 主题配置 ==========
export function getThemeConfig() {
    return request({ url: '/theme', method: 'get', skipAuthRedirect: true, silent: true })
}

export function updateThemeConfig(data) {
  return request({ url: '/theme', method: 'put', data })
}

// ========== 部门管理 ==========
export function listDepartments(keyword) {
  return request({ url: '/departments', method: 'get', params: keyword ? { keyword } : {} })
}

export function getDepartment(id) {
  return request({ url: `/departments/${id}`, method: 'get' })
}

export function createDepartment(data) {
  return request({ url: '/departments', method: 'post', data })
}

export function updateDepartment(id, data) {
  return request({ url: `/departments/${id}`, method: 'put', data })
}

export function deleteDepartment(id) {
  return request({ url: `/departments/${id}`, method: 'delete' })
}
