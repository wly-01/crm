import { createRouter, createWebHistory, RouterView } from 'vue-router'
import { getToken, getUser } from '@/utils/auth'
import { hasPermission } from '@/utils/permission'

function landingPage(user=getUser()) {
  if(hasPermission(user,'dashboard')) return '/dashboard/overview'
  if(hasPermission(user,'fulfillment')) return '/fulfillment'
  if(hasPermission(user,'aftersales')) return '/aftersales'
  if(hasPermission(user,'todo')) return '/todo'
  return '/profile'
}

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
    redirect: () => landingPage(),
    children: [
      {path:'assistant',name:'Assistant',component:()=>import('@/views/assistant/index.vue'),meta:{title:'AI助手',icon:'ChatDotRound',permission:'assistant'}},
      { path:'fulfillment',name:'Fulfillment',component:()=>import('@/views/operations/Fulfillment.vue'),meta:{title:'仓储发货',icon:'Box',permission:'fulfillment'} },
      { path:'aftersales',name:'AfterSales',component:()=>import('@/views/operations/AfterSales.vue'),meta:{title:'售后工单',icon:'Service',permission:'aftersales'} },
      { path:'menu/:id',name:'MenuDescription',component:()=>import('@/views/menu/index.vue'),meta:{title:'功能说明',hidden:true} },
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: RouterView,
        redirect: '/dashboard/overview',
        meta: { title: '工作台', icon: 'HomeFilled', permission: 'dashboard' },
        children: [
          { path:'overview', name:'DashboardOverview', component:()=>import('@/views/dashboard/index.vue'), meta:{title:'数据概况',menuCode:'dashboard:overview'} },
          { path:'trend', name:'DashboardTrend', component:()=>import('@/views/data/customer-analysis.vue'), meta:{title:'客户趋势',menuCode:'dashboard:trend'} }
        ]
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
            meta: { title: '销售线索', menuCode: 'clue:lead' }
          },
          {
            path: 'pool',
            name: 'CluePool',
            component: () => import('@/views/clue/pool.vue'),
            meta: { title: '线索池', menuCode: 'clue:pool' }
          }
        ]
      },
      {
        path: 'customer',
        name: 'Customer',
        redirect: '/customer/list',
        meta: { title: '客户', icon: 'User', permission: 'customer' },
        children: [
          {path:'detail/:id',name:'CustomerWorkspace',component:()=>import('@/views/customer/workspace.vue'),meta:{title:'客户详情',hidden:true}},
          {
            path: 'list',
            name: 'CustomerList',
            component: () => import('@/views/customer/list.vue'),
            meta: { title: '客户管理', menuCode: 'customer:list' }
          },
          {
            path: 'sea',
            name: 'PublicSea',
            component: () => import('@/views/customer/sea.vue'),
            meta: { title: '公海客户', menuCode: 'customer:sea' }
          },
          {
            path: 'contact',
            name: 'Contact',
            component: () => import('@/views/customer/contact.vue'),
            meta: { title: '联系人', menuCode: 'customer:contact' }
          },
          {
            path: 'follow',
            name: 'FollowRecord',
            component: () => import('@/views/customer/follow.vue'),
            meta: { title: '跟进记录', menuCode: 'customer:follow' }
          }
        ]
      },
      {
        path: 'product',
        name: 'Product',
        redirect: '/product/archive',
        meta: { title: '产品', icon: 'Goods', permission: 'product' },
        children: [
          { path: 'inventory', name: 'Inventory', component: () => import('@/views/product/inventory.vue'), meta: { title: '库存管理', menuCode: 'product:inventory' } },
            {
            path: 'archive',
            name: 'ProductArchive',
            component: () => import('@/views/product/index.vue'),
            meta: { title: '产品档案', menuCode: 'product:archive' }
          },
          {
            path: 'category',
            name: 'ProductCategory',
            component: () => import('@/views/product/category.vue'),
            meta: { title: '产品分类', menuCode: 'product:category' }
          },
          {
            path: 'unit',
            name: 'ProductUnit',
            component: () => import('@/views/product/unit.vue'),
            meta: { title: '产品单位', menuCode: 'product:unit' }
          }
        ]
      },
      {
        path: 'order',
        name: 'Order',
        redirect: '/order/sales',
        meta: { title: '订单', icon: 'Tickets', permission: 'order' },
        children: [
          {path:'quotations',name:'Quotations',component:()=>import('@/views/order/quotations.vue'),meta:{title:'报价单',menuCode:'order:quotations'}},
          { path:'sales',name:'SalesOrders',component:()=>import('@/views/order/sales.vue'),meta:{title:'销售订单',menuCode:'order:sales'} },
          { path:'pricing',name:'OrderPricing',component:()=>import('@/views/order/pricing.vue'),meta:{title:'优惠与套餐',menuCode:'order:pricing'} },
          {
            path: 'contract',
            name: 'Contract',
            component: () => import('@/views/order/contract.vue'),
            meta: { title: '合同管理', menuCode: 'order:contract' }
          },
          {
            path: 'payment',
            name: 'Payment',
            component: () => import('@/views/order/payment.vue'),
            meta: { title: '回款管理', menuCode: 'order:payment' }
          }
        ]
      },
      {
        path: 'approval',
        name: 'Approval',
        component: RouterView,
        redirect: to => ({path:to.query.contractApproval ? '/approval/contracts' : '/approval/orders',query:to.query}),
        meta: { title: '审批', icon: 'Stamp', permission: 'approval' },
        children: [
          {path:'quotations',name:'QuotationApproval',component:()=>import('@/views/approval/QuotationApprovalPage.vue'),meta:{title:'报价审批',menuCode:'approval:quotation'}},
          {path:'orders',name:'OrderApproval',component:()=>import('@/views/approval/index.vue'),meta:{title:'订单审批',menuCode:'approval:list'}},
          {path:'contracts',name:'ContractApproval',component:()=>import('@/views/approval/ContractApprovalPage.vue'),meta:{title:'合同审批',menuCode:'approval:contract'}}
        ]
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
            meta: { title: '客户分析', menuCode: 'data:customer' }
          },
          {
            path: 'funnel-analysis',
            name: 'FunnelAnalysis',
            component: () => import('@/views/data/funnel-analysis.vue'),
            meta: { title: '销售漏斗分析', menuCode: 'data:funnel' }
          },
          {
            path: 'follow-analysis',
            name: 'FollowAnalysis',
            component: () => import('@/views/data/follow-analysis.vue'),
            meta: { title: '客户跟进分析', menuCode: 'data:follow' }
          },
          {
            path: 'payment-analysis',
            name: 'PaymentAnalysis',
            component: () => import('@/views/data/payment-analysis.vue'),
            meta: { title: '销售与回款分析', menuCode: 'data:payment' }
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
            meta: { title: '员工管理', menuCode: 'setting:employee' }
          },
          {
            path: 'role',
            name: 'Role',
            component: () => import('@/views/setting/role/index.vue'),
            meta: { title: '角色管理', menuCode: 'setting:role' }
          },
          {
            path: 'department',
            name: 'Department',
            component: () => import('@/views/setting/department/index.vue'),
            meta: { title: '部门管理', menuCode: 'setting:department' }
          },
          {
            path: 'permission',
            name: 'Permission',
            component: () => import('@/views/setting/permission/index.vue'),
            meta: { title: '权限管理', menuCode: 'setting:permission' }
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
  if (user?.handoverOnly && to.path !== '/clue/lead') {
    next('/clue/lead')
    return
  }
  const permission = to.meta?.permission

  if (permission && !hasPermission(user, permission)) {
    if(landingPage(user)!==to.path){next(landingPage(user));return}
    // 无权限：跳转到工作台（若已在工作台则放行，避免死循环）
    if (to.path === '/dashboard' || to.path === '/dashboard/overview') {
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
