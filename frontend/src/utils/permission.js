// 权限工具：基于登录用户信息中的 permissions 数组做校验
// 后端登录接口返回的 user.permissions 已是一级功能模块 key 的集合

// 根据用户信息判断是否拥有某个权限
export function hasPermission(userInfo, permission) {
  // 无 permission 标识的功能默认所有人可见（如个人信息、工作台首页等）
  if (!permission) return true

  // userInfo 不存在或没有 permissions 字段时，兜底允许访问工作台
  if (!userInfo) return permission === 'dashboard'

  const roles = userInfo.roles
  const permissions = userInfo.permissions

  // 系统管理员拥有全部权限
  if (Array.isArray(roles) && roles.includes('系统管理员')) {
    return true
  }

  // 基于后端返回的 permissions 数组判断
  if (Array.isArray(permissions)) {
    return permissions.includes(permission)
  }

  // 兜底：无权限信息时默认允许工作台
  return permission === 'dashboard'
}
