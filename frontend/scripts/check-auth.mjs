import { readFileSync } from 'node:fs'
import assert from 'node:assert/strict'

// 执行真实请求拦截器，模拟401响应，验证不会触发页面刷新循环。
let token = null
let navigations = 0
let responseError
const axios = { create: () => ({ interceptors: {
  request: { use() {} },
  response: { use(success, error) { responseError = error } }
} }) }
const source = readFileSync(new URL('../src/utils/request.js', import.meta.url), 'utf8')
  .replace(/^\uFEFF/, '')
  .replace(/^import[^\r\n]*\r?\n/gm, '')
  .replace('import.meta.env.VITE_API_BASE_URL', 'undefined')
  .replace('export default service', 'return service')
const storage = { removeItem(key) { if (key === 'crm_token') token = null } }
new Function('axios', 'getToken', 'ElMessage', 'localStorage', 'window', source)(
  axios, () => token, { error() {} }, storage, { dispatchEvent() { navigations++ } }
)
async function unauthorized(url, extra = {}) {
  await assert.rejects(responseError({ config: { url, ...extra }, response: { status: 401, data: {} } }))
}
await unauthorized('/theme')
assert.equal(navigations, 0)
token = 'active'
await unauthorized('/theme', { skipAuthRedirect: true, silent: true })
assert.equal(token, 'active')
await unauthorized('/auth/login')
assert.equal(token, 'active')
await unauthorized('/auth/info', { headers: { Authorization: 'Bearer previous' } })
assert.equal(token, 'active')
await unauthorized('/auth/info', { headers: { Authorization: 'Bearer active' } })
await unauthorized('/time')
assert.equal(token, null)
assert.equal(navigations, 1)
console.log('Passed: logged-out, optional theme, wrong password, stale response and single-expiry redirect')
