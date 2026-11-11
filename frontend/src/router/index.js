import { createRouter, createWebHistory } from 'vue-router'
import { getToken, getUser } from '@/utils/auth'
import { hasPermission } from '@/utils/permission'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/index.vue'),
    meta: { title: '登录' }
  },
  {
    path: '/',
    component: () => import('@/layout/index.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/index.vue'),
        meta: { title: '工作台', icon: 'HomeFilled', permission: 'dashboard' }
      },
      {
        path: 'todo',
        name: 'Todo',
        component: () => import('@/views/todo/index.vue'),
        meta: { title: '待办', icon: 'Calendar', permission: 'todo' }
      },
      {
        path: 'target',
        name: 'BusinessTarget',
        component: () => import('@/views/target/index.vue'),
        meta: { title: '业务目标', icon: 'Aim', permission: 'target' }
      },
      {
        path: 'profile',
        name: 'Profile',
        component: () => import('@/views/profile/index.vue'),
        meta: { title: '个人信息', hidden: true }
      },
      {
        path: 'clue',
        name: 'Clue',
        redirect: '/clue/lead',
        meta: { title: '线索', icon: 'Guide', permission: 'clue' },
        children: [
          {
            path: 'lead',
            name: 'Lead',
            component: () => import('@/views/clue/lead.vue'),
            meta: { title: '销售线索' }
          },
          {
            path: 'pool',
            name: 'CluePool',
            component: () => import('@/views/clue/pool.vue'),
            meta: { title: '线索池' }
          }
        ]
      },
      {
        path: 'customer',
        name: 'Customer',
        redirect: '/customer/list',
        meta: { title: '客户', icon: 'User', permission: 'customer' },
        children: [
          {
            path: 'list',
            name: 'CustomerList',
            component: () => import('@/views/customer/list.vue'),
            meta: { title: '客户' }
          },
          {
            path: 'sea',
            name: 'PublicSea',
            component: () => import('@/views/customer/sea.vue'),
            meta: { title: '公海客户' }
          },
          {
            path: 'contact',
            name: 'Contact',
            component: () => import('@/views/customer/contact.vue'),
            meta: { title: '联系人' }
          },
          {
            path: 'follow',
            name: 'FollowRecord',
            component: () => import('@/views/customer/follow.vue'),
            meta: { title: '跟进记录' }
          }
        ]
      },
      {
        path: 'opportunity',
        name: 'Opportunity',
        component: () => import('@/views/opportunity/index.vue'),
        meta: { title: '商机', icon: 'TrendCharts', permission: 'opportunity' }
      },
      {
        path: 'order',
        name: 'Order',
        redirect: '/order/product',
        meta: { title: '订单', icon: 'Tickets', permission: 'order' },
        children: [
          {
            path: 'product',
            name: 'Product',
            component: () => import('@/views/order/product.vue'),
            meta: { title: '产品' }
          },
          {
            path: 'contract',
            name: 'Contract',
            component: () => import('@/views/order/contract.vue'),
            meta: { title: '合同' }
          },
          {
            path: 'payment',
            name: 'Payment',
            component: () => import('@/views/order/payment.vue'),
            meta: { title: '回款' }
          }
        ]
      },
      {
        path: 'approval',
        name: 'Approval',
        component: () => import('@/views/approval/index.vue'),
        meta: { title: '审批', icon: 'Stamp', permission: 'approval' }
      },
      {
        path: 'data',
        name: 'Data',
        redirect: '/data/customer-analysis',
        meta: { title: '数据', icon: 'DataAnalysis', permission: 'data' },
        children: [
          {
            path: 'customer-analysis',
            name: 'CustomerAnalysis',
            component: () => import('@/views/data/customer-analysis.vue'),
            meta: { title: '客户分析' }
          },
          {
            path: 'funnel-analysis',
            name: 'FunnelAnalysis',
            component: () => import('@/views/data/funnel-analysis.vue'),
            meta: { title: '销售漏斗分析' }
          },
          {
            path: 'follow-analysis',
            name: 'FollowAnalysis',
            component: () => import('@/views/data/follow-analysis.vue'),
            meta: { title: '客户跟进分析' }
          },
          {
            path: 'payment-analysis',
            name: 'PaymentAnalysis',
            component: () => import('@/views/data/payment-analysis.vue'),
            meta: { title: '合同回款分析' }
          }
        ]
      },
      {
        path: 'setting',
        name: 'Setting',
        redirect: '/setting/employee',
        meta: { title: '设置', icon: 'Setting', permission: 'setting' },
        children: [
          {
            path: 'employee',
            name: 'Employee',
            component: () => import('@/views/setting/employee/index.vue'),
            meta: { title: '员工管理' }
          },
          {
            path: 'role',
            name: 'Role',
            component: () => import('@/views/setting/role/index.vue'),
            meta: { title: '角色管理' }
          },
          {
            path: 'department',
            name: 'Department',
            component: () => import('@/views/setting/department/index.vue'),
            meta: { title: '部门管理' }
          },
          {
            path: 'permission',
            name: 'Permission',
            component: () => import('@/views/setting/permission/index.vue'),
            meta: { title: '权限管理' }
          }
        ]
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/'
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  const token = getToken()
  if (to.path === '/login') {
    token ? next('/') : next()
    return
  }

  if (!token) {
    next('/login')
    return
  }

  // 权限校验：根据当前登录用户信息，判断是否有权访问目标路由
  const user = getUser()
  const permission = to.meta?.permission

  if (permission && !hasPermission(user, permission)) {
    // 无权限：跳转到工作台（若已在工作台则放行，避免死循环）
    if (to.path === '/dashboard') {
      next()
    } else {
      next('/dashboard')
    }
    return
  }

  next()
})

router.afterEach((to) => {
  document.title = to.meta?.title
    ? `${to.meta.title} - 慕安 CRM`
    : '慕安 CRM'
})

export default router
