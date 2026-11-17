import request from '@/utils/request'

// ============ 线索 ============
export function listLeads(params) {
  return request({ url: '/leads', method: 'get', params })
}
export function listLeadPool(keyword) {
  return request({ url: '/leads/pool', method: 'get', params: keyword ? { keyword } : {} })
}
export function getLead(id) {
  return request({ url: `/leads/${id}`, method: 'get' })
}
export function createLead(data) {
  return request({ url: '/leads', method: 'post', data })
}
export function updateLead(id, data) {
  return request({ url: `/leads/${id}`, method: 'put', data })
}
export function deleteLead(id) {
  return request({ url: `/leads/${id}`, method: 'delete' })
}
export function claimLead(id) {
  return request({ url: `/leads/${id}/claim`, method: 'post' })
}
export function leadToPool(id, reason) {
  return request({ url: `/leads/${id}/to-pool`, method: 'post', data: { reason } })
}

// ============ 客户 ============
export function listCustomers(params) {
  return request({ url: '/customers', method: 'get', params })
}
export function listCustomerPool(keyword) {
  return request({ url: '/customers/pool', method: 'get', params: keyword ? { keyword } : {} })
}
export function getCustomer(id) {
  return request({ url: `/customers/${id}`, method: 'get' })
}
export function createCustomer(data) {
  return request({ url: '/customers', method: 'post', data })
}
export function updateCustomer(id, data) {
  return request({ url: `/customers/${id}`, method: 'put', data })
}
export function deleteCustomer(id) {
  return request({ url: `/customers/${id}`, method: 'delete' })
}
export function claimCustomer(id) {
  return request({ url: `/customers/${id}/claim`, method: 'post' })
}
export function customerToPool(id, reason) {
  return request({ url: `/customers/${id}/to-pool`, method: 'post', data: { reason } })
}

// ============ 联系人 ============
export function listContacts(keyword) {
  return request({ url: '/contacts', method: 'get', params: keyword ? { keyword } : {} })
}
export function createContact(data) {
  return request({ url: '/contacts', method: 'post', data })
}
export function updateContact(id, data) {
  return request({ url: `/contacts/${id}`, method: 'put', data })
}
export function deleteContact(id) {
  return request({ url: `/contacts/${id}`, method: 'delete' })
}

// ============ 跟进 ============
export function listFollows(keyword) {
  return request({ url: '/follows', method: 'get', params: keyword ? { keyword } : {} })
}
export function createFollow(data) {
  return request({ url: '/follows', method: 'post', data })
}

// ============ 产品 ============
export function listProducts(params) {
  return request({ url: '/products', method: 'get', params })
}
export function getProduct(id) {
  return request({ url: `/products/${id}`, method: 'get' })
}
export function createProduct(data) {
  return request({ url: '/products', method: 'post', data })
}
export function updateProduct(id, data) {
  return request({ url: `/products/${id}`, method: 'put', data })
}
export function deleteProduct(id) {
  return request({ url: `/products/${id}`, method: 'delete' })
}

// ============ 产品分类 ============
export function listProductCategories() {
  return request({ url: '/product-categories', method: 'get' })
}
export function createProductCategory(data) {
  return request({ url: '/product-categories', method: 'post', data })
}
export function updateProductCategory(id, data) {
  return request({ url: `/product-categories/${id}`, method: 'put', data })
}
export function deleteProductCategory(id) {
  return request({ url: `/product-categories/${id}`, method: 'delete' })
}

// ============ 产品单位 ============
export function listProductUnits() {
  return request({ url: '/product-units', method: 'get' })
}
export function createProductUnit(data) {
  return request({ url: '/product-units', method: 'post', data })
}
export function updateProductUnit(id, data) {
  return request({ url: `/product-units/${id}`, method: 'put', data })
}
export function deleteProductUnit(id) {
  return request({ url: `/product-units/${id}`, method: 'delete' })
}

// ============ 合同 ============
export function listContracts(params) {
  return request({ url: '/contracts', method: 'get', params })
}
export function getContract(id) {
  return request({ url: `/contracts/${id}`, method: 'get' })
}
export function createContract(data) {
  return request({ url: '/contracts', method: 'post', data })
}
export function updateContract(id, data) {
  return request({ url: `/contracts/${id}`, method: 'put', data })
}
export function deleteContract(id) {
  return request({ url: `/contracts/${id}`, method: 'delete' })
}

// ============ 回款 ============
export function listPayments(params) {
  return request({ url: '/payments', method: 'get', params })
}
export function getPayment(id) {
  return request({ url: `/payments/${id}`, method: 'get' })
}
export function createPayment(data) {
  return request({ url: '/payments', method: 'post', data })
}
export function updatePayment(id, data) {
  return request({ url: `/payments/${id}`, method: 'put', data })
}
export function deletePayment(id) {
  return request({ url: `/payments/${id}`, method: 'delete' })
}

// ============ 审批 ============
export function listApprovals(tab) {
  return request({ url: '/approvals', method: 'get', params: tab ? { tab } : {} })
}
export function getApproval(id) {
  return request({ url: `/approvals/${id}`, method: 'get' })
}
export function createApproval(data) {
  return request({ url: '/approvals', method: 'post', data })
}
export function approveApproval(id, pass) {
  return request({ url: `/approvals/${id}/approve`, method: 'post', data: { pass } })
}
