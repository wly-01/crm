// 前端演示账号（后端未就绪时使用）
// 注意：正式上线后应删除此文件，改为走后端接口校验
//
// roles: 该用户拥有的角色名称列表
// 登录后系统会根据角色合并出用户的权限集合，用于动态渲染左侧菜单

export const DEMO_ACCOUNTS = [
  {
    employeeNo: 'admin',
    password: '123456',
    user: {
      employeeNo: 'admin',
      name: '林致远',
      roles: ['系统管理员'],
      department: '销售一部',
      position: '销售总监',
      phone: '138****0000',
      email: 'lin@muan.com',
      wechat: 'lin_zhiyuan',
      gender: '男',
      birth: '1988-05-12'
    }
  },
  {
    employeeNo: '1001',
    password: '123456',
    user: {
      employeeNo: '1001',
      name: '张三',
      roles: ['销售经理'],
      department: '销售二部',
      position: '部门经理',
      phone: '139****1111',
      email: 'zhang@muan.com',
      wechat: 'zhang_san',
      gender: '男',
      birth: '1990-08-20'
    }
  },
  {
    employeeNo: '1003',
    password: '123456',
    user: {
      employeeNo: '1003',
      name: '赵强',
      roles: ['销售专员'],
      department: '销售二部',
      position: '销售专员',
      phone: '136****3333',
      email: 'zhao@muan.com',
      wechat: 'zhao_qiang',
      gender: '男',
      birth: '1995-11-02'
    }
  },
  {
    employeeNo: '1005',
    password: '123456',
    user: {
      employeeNo: '1005',
      name: '陈涛',
      roles: ['财务专员'],
      department: '财务部',
      position: '财务主管',
      phone: '133****5555',
      email: 'chen@muan.com',
      wechat: 'chen_tao',
      gender: '男',
      birth: '1987-01-25'
    }
  }
]
