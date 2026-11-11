// 组织与权限相关的演示数据（后端未就绪时使用）

// 部门树
export const DEPARTMENTS = [
  {
    id: 1, name: '销售中心', manager: '林致远', memberCount: 40, createTime: '2026-01-01',
    children: [
      { id: 11, name: '销售一部', manager: '王芳', memberCount: 18, createTime: '2026-01-01' },
      { id: 12, name: '销售二部', manager: '张三', memberCount: 22, createTime: '2026-01-01' }
    ]
  },
  {
    id: 2, name: '运营中心', manager: '李娜', memberCount: 15, createTime: '2026-01-01',
    children: [
      { id: 21, name: '市场部', manager: '李娜', memberCount: 9, createTime: '2026-01-01' },
      { id: 22, name: '客服部', manager: '刘芳', memberCount: 6, createTime: '2026-03-01' }
    ]
  },
  {
    id: 3, name: '职能中心', manager: '陈涛', memberCount: 12, createTime: '2026-01-01',
    children: [
      { id: 31, name: '财务部', manager: '陈涛', memberCount: 5, createTime: '2026-01-01' },
      { id: 32, name: '人事部', manager: '孙悦', memberCount: 4, createTime: '2026-02-01' }
    ]
  }
]

// 部门下拉（扁平化）
export const DEPARTMENT_OPTIONS = [
  { value: '销售一部', label: '销售一部' },
  { value: '销售二部', label: '销售二部' },
  { value: '市场部', label: '市场部' },
  { value: '客服部', label: '客服部' },
  { value: '财务部', label: '财务部' },
  { value: '人事部', label: '人事部' }
]

// 角色
export const ROLES = [
  {
    id: 1, name: '系统管理员', code: 'ROLE_ADMIN', memberCount: 2,
    desc: '拥有系统全部权限', status: '启用', createTime: '2026-01-01',
    permissions: ['dashboard', 'todo', 'clue', 'customer', 'opportunity', 'order', 'approval', 'data', 'target', 'setting']
  },
  {
    id: 2, name: '销售经理', code: 'ROLE_SALES_MANAGER', memberCount: 6,
    desc: '管理销售团队，查看部门数据', status: '启用', createTime: '2026-01-01',
    permissions: ['dashboard', 'todo', 'clue', 'customer', 'opportunity', 'order', 'data', 'target']
  },
  {
    id: 3, name: '销售专员', code: 'ROLE_SALES', memberCount: 32,
    desc: '负责客户跟进与商机转化', status: '启用', createTime: '2026-01-01',
    permissions: ['dashboard', 'todo', 'clue', 'customer', 'opportunity', 'target']
  },
  {
    id: 4, name: '市场专员', code: 'ROLE_MARKETING', memberCount: 5,
    desc: '负责线索获取与市场活动', status: '启用', createTime: '2026-02-10',
    permissions: ['dashboard', 'todo', 'clue', 'data', 'target']
  },
  {
    id: 5, name: '财务专员', code: 'ROLE_FINANCE', memberCount: 4,
    desc: '负责回款与合同管理', status: '启用', createTime: '2026-02-10',
    permissions: ['dashboard', 'order', 'approval', 'data', 'target']
  }
]

// 员工（每个员工只属一个部门，可拥有多个角色）
export const EMPLOYEES = [
  {
    id: 1, employeeNo: 'admin', name: '林致远', department: '销售一部',
    roles: ['系统管理员', '销售经理'], position: '销售总监', phone: '138****0000',
    email: 'lin@muan.com', wechat: 'lin_zhiyuan', gender: '男', birth: '1988-05-12',
    status: '在职', createTime: '2026-01-01'
  },
  {
    id: 2, employeeNo: '1001', name: '张三', department: '销售二部',
    roles: ['销售经理'], position: '部门经理', phone: '139****1111',
    email: 'zhang@muan.com', wechat: 'zhang_san', gender: '男', birth: '1990-08-20',
    status: '在职', createTime: '2026-01-01'
  },
  {
    id: 3, employeeNo: '1002', name: '王芳', department: '销售一部',
    roles: ['销售经理', '市场专员'], position: '高级销售', phone: '137****2222',
    email: 'wang@muan.com', wechat: 'wang_fang', gender: '女', birth: '1992-03-15',
    status: '在职', createTime: '2026-01-01'
  },
  {
    id: 4, employeeNo: '1003', name: '赵强', department: '销售二部',
    roles: ['销售专员'], position: '销售专员', phone: '136****3333',
    email: 'zhao@muan.com', wechat: 'zhao_qiang', gender: '男', birth: '1995-11-02',
    status: '在职', createTime: '2026-03-01'
  },
  {
    id: 5, employeeNo: '1004', name: '李娜', department: '市场部',
    roles: ['市场专员'], position: '市场经理', phone: '135****4444',
    email: 'li@muan.com', wechat: 'li_na', gender: '女', birth: '1991-07-08',
    status: '在职', createTime: '2026-02-10'
  },
  {
    id: 6, employeeNo: '1005', name: '陈涛', department: '财务部',
    roles: ['财务专员'], position: '财务主管', phone: '133****5555',
    email: 'chen@muan.com', wechat: 'chen_tao', gender: '男', birth: '1987-01-25',
    status: '在职', createTime: '2026-02-10'
  }
]

// 权限树（参考角色管理的权限信息结构）
export const PERMISSION_TREE = [
  {
    id: 'dashboard', name: '概况', children: [
      { id: 'dashboard:overview', name: '数据概况' },
      { id: 'dashboard:trend', name: '客户趋势' },
      { id: 'dashboard:common', name: '常用功能' },
      { id: 'dashboard:public', name: '公共中心' },
      { id: 'dashboard:funnel', name: '销售漏斗' },
      { id: 'dashboard:payment', name: '回款金额趋势' }
    ]
  },
  {
    id: 'clue', name: '线索', children: [
      { id: 'clue:lead', name: '销售线索' },
      { id: 'clue:pool', name: '线索池' }
    ]
  },
  {
    id: 'customer', name: '客户', children: [
      { id: 'customer:list', name: '客户管理' },
      { id: 'customer:sea', name: '公海客户' },
      { id: 'customer:contact', name: '联系人' },
      { id: 'customer:follow', name: '跟进记录' }
    ]
  },
  {
    id: 'opportunity', name: '商机', children: [
      { id: 'opportunity:list', name: '商机管理' },
      { id: 'opportunity:stage', name: '销售阶段' }
    ]
  },
  {
    id: 'order', name: '订单', children: [
      { id: 'order:product', name: '产品管理' },
      { id: 'order:contract', name: '合同管理' },
      { id: 'order:payment', name: '回款管理' }
    ]
  },
  {
    id: 'approval', name: '审批', children: [
      { id: 'approval:list', name: '审批管理' },
      { id: 'approval:flow', name: '审批流程' }
    ]
  },
  {
    id: 'data', name: '数据', children: [
      { id: 'data:customer', name: '客户分析' },
      { id: 'data:funnel', name: '销售漏斗分析' },
      { id: 'data:follow', name: '客户跟进分析' },
      { id: 'data:payment', name: '合同回款分析' }
    ]
  },
  {
    id: 'setting', name: '设置', children: [
      { id: 'setting:employee', name: '员工管理' },
      { id: 'setting:role', name: '角色管理' },
      { id: 'setting:department', name: '部门管理' }
    ]
  }
]

export const GENDER_OPTIONS = ['男', '女']
export const STATUS_OPTIONS = ['在职', '离职']
