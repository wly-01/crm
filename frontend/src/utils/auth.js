const TOKEN_KEY = 'crm_token'
const USER_KEY = 'crm_user'

export function getToken() {
  return localStorage.getItem(TOKEN_KEY)
}

export function setToken(token) {
  localStorage.setItem(TOKEN_KEY, token)
}

export function removeToken() {
  localStorage.removeItem(TOKEN_KEY)
}

export function getUser() {
  const raw = localStorage.getItem(USER_KEY)
  try {
    if (!raw) return null
    const user = JSON.parse(raw)
    // 向后兼容：旧数据只有 role（单数），自动转为 roles 数组
    if (user && !Array.isArray(user.roles) && user.role) {
      user.roles = [user.role]
    }
    return user
  } catch {
    return null
  }
}

export function setUser(user) {
  localStorage.setItem(USER_KEY, JSON.stringify(user))
}

export function removeUser() {
  localStorage.removeItem(USER_KEY)
}
