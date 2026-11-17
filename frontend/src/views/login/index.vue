<template>
  <div class="login-page">
    <!-- 左侧品牌宣传区 -->
    <div class="brand-panel">
      <div class="brand-logo">
        <div class="logo-icon">✚</div>
        <div class="logo-text">
          <span class="logo-name">慕安 CRM</span>
          <span class="logo-en">MU'AN CUSTOMER PLATFORM</span>
        </div>
      </div>

      <div class="version-tag">
        <span class="dot"></span>客户关系管理平台 · v2.6
      </div>

      <h1 class="brand-title">把客户关系，做成可复利的资产。</h1>
      <p class="brand-desc">
        从线索获取到回款结算，一条数据链路贯穿销售全流程。让团队在同一张图上协作，让每一单采购需求都有清晰的下一步。
      </p>

      <div class="features">
        <div class="feature-item">
          <el-icon><Connection /></el-icon>
          <div>
            <div class="feature-title">线索到回款全流程</div>
            <div class="feature-sub">线索、客户、合同、回款一体化管理</div>
          </div>
        </div>
        <div class="feature-item">
          <el-icon><DataAnalysis /></el-icon>
          <div>
            <div class="feature-title">经营数据可视化</div>
            <div class="feature-sub">实时洞察与业绩看板，进度一目了然</div>
          </div>
        </div>
        <div class="feature-item">
          <el-icon><OfficeBuilding /></el-icon>
          <div>
            <div class="feature-title">团队协作与权限</div>
            <div class="feature-sub">部门、角色、审批流按需自定义</div>
          </div>
        </div>
      </div>

      <div class="brand-card">
        <div class="brand-card-head">
          <span>本月成交金额</span>
          <span class="head-right">
            <span class="brand-card-rate">+12.4%</span>
            <span class="live-tag">实时</span>
          </span>
        </div>
        <div class="brand-card-value">¥1,286,400</div>
        <div class="brand-card-progress">
          <div class="progress-bar"><div class="progress-inner" style="width: 72%"></div></div>
          <span>目标：¥1,500,000</span>
        </div>
      </div>

      <div class="brand-footer">
        <span>3,200+ 企业团队在用</span>
        <span>99.98% 服务可用性</span>
        <span>7×24 客户成功支持</span>
      </div>
    </div>

    <!-- 右侧登录表单区 -->
    <div class="form-panel">
      <div class="form-wrap">
        <h2 class="form-title">欢迎回来</h2>
        <p class="form-sub">登录后继续你的客户经营工作</p>

        <el-form
          ref="loginFormRef"
          :model="loginForm"
          :rules="loginRules"
            @submit.prevent
          size="large"
          @keyup.enter="handleLogin"
        >
          <el-form-item prop="employeeNo">
            <el-input
              v-model="loginForm.employeeNo"
              placeholder="请输入员工编号或手机号"
              :prefix-icon="User"
              clearable
            />
          </el-form-item>

          <el-form-item prop="password">
            <el-input
              v-model="loginForm.password"
              type="password"
              placeholder="请输入密码"
              :prefix-icon="Lock"
              show-password
            />
          </el-form-item>

          <div class="form-options">
            <el-checkbox v-model="rememberMe">记住账号</el-checkbox>
            <el-link type="primary" :underline="false" @click="ElMessageBox.alert('请联系系统管理员核实员工编号及身份。管理员可在“设置 → 员工管理 → 重置密码”中设置新密码。收到新密码后，请登录并在个人信息中修改密码。系统不会通过此入口直接修改密码。','忘记密码',{confirmButtonText:'我知道了'})">忘记密码？</el-link>
          </div>

          <el-button
            type="primary"
            class="login-btn"
            :loading="loading"
            @click="handleLogin"
          >
            登录
          </el-button>
        </el-form>

        <div class="demo-box">
          <div class="demo-box-content">
            <span class="demo-text">测试账号（密码均为 123456）：</span>
            <div class="demo-accounts">
              <button v-for="account in LOGIN_SHORTCUTS" :key="account.employeeNo" type="button" class="demo-account" @click="fillDemo(account.employeeNo)">{{ account.employeeNo }} {{ account.label }}</button>
            </div>
          </div>
        </div>

        <p class="agreement">
          登录即表示同意 《服务协议》 与 《隐私政策》
        </p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { User, Lock, Connection, DataAnalysis, OfficeBuilding } from '@element-plus/icons-vue'
import { useUserStore } from '@/store/user'
import { LOGIN_SHORTCUTS } from '@/config/login-shortcuts'

const router = useRouter()
const userStore = useUserStore()

const loginFormRef = ref(null)
const loading = ref(false)
const rememberMe = ref(false)

const loginForm = reactive({
  employeeNo: '',
  password: ''
})

const loginRules = {
  employeeNo: [{ required: true, message: '请输入员工编号或手机号', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度为 6 - 20 位', trigger: 'blur' }
  ]
}

const fillDemo = (no = 'admin') => {
  loginForm.employeeNo = no
  loginForm.password = '123456'
}

const handleLogin = () => {
  loginFormRef.value?.validate(async (valid) => {
    if (!valid) return
    loading.value = true
    try {
      await userStore.login({
        employeeNo: loginForm.employeeNo,
        password: loginForm.password
      })
      ElMessage.success('登录成功')
      router.push('/')
    } catch (e) {
      if (e?.isDemoLoginFailed) {
        ElMessage.error('员工编号或密码错误')
      }
    } finally {
      loading.value = false
    }
  })
}
</script>

<style scoped>
.login-page {
  display: flex;
  height: 100%;
  width: 100%;
}

/* 左侧品牌区 */
.brand-panel {
  flex: 1 1 56%;
  min-width: 0;
  background: linear-gradient(160deg, #0d1b2a 0%, #12263f 55%, #16437a 100%);
  color: #fff;
  padding: 40px clamp(32px, 5vw, 96px);
  display: flex;
  flex-direction: column;
  justify-content: center;
  position: relative;
  overflow-y: auto;
  overflow-x: hidden;
}

.brand-logo {
  display: flex;
  align-items: center;
  gap: 12px;
}

.logo-icon {
  width: 40px;
  height: 40px;
  background: #409eff;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  color: #fff;
}

.logo-text {
  display: flex;
  flex-direction: column;
}

.logo-name {
  font-size: 20px;
  font-weight: 700;
}

.logo-en {
  font-size: 10px;
  letter-spacing: 1px;
  color: #8ba3c0;
}

.version-tag {
  margin-top: 24px;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: #9fb6d0;
}

.version-tag .dot {
  width: 8px;
  height: 8px;
  background: #67c23a;
  border-radius: 50%;
}

.brand-title {
  margin-top: 28px;
  font-size: 34px;
  line-height: 1.4;
  font-weight: 700;
  max-width: 600px;
}

.brand-desc {
  margin-top: 12px;
  font-size: 15px;
  line-height: 1.7;
  color: #9fb6d0;
  max-width: 600px;
}

.features {
  margin-top: 28px;
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.feature-item {
  display: flex;
  align-items: flex-start;
  gap: 14px;
}

.feature-item .el-icon {
  font-size: 22px;
  color: #409eff;
  margin-top: 2px;
}

.feature-title {
  font-size: 15px;
  font-weight: 600;
}

.feature-sub {
  font-size: 13px;
  color: #8ba3c0;
  margin-top: 3px;
}

.brand-card {
  margin-top: 28px;
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(255, 255, 255, 0.12);
  border-radius: 12px;
  padding: 20px;
  position: relative;
  max-width: 560px;
}

.brand-card-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 13px;
  color: #9fb6d0;
}

.head-right {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.live-tag {
  background: rgba(64, 158, 255, 0.2);
  color: #66b1ff;
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 10px;
}

.brand-card-value {
  font-size: 30px;
  font-weight: 700;
  margin-top: 10px;
}

.brand-card-progress {
  margin-top: 12px;
  font-size: 12px;
  color: #8ba3c0;
}

.progress-bar {
  height: 6px;
  background: rgba(255, 255, 255, 0.15);
  border-radius: 3px;
  margin-bottom: 8px;
  overflow: hidden;
}

.progress-inner {
  height: 100%;
  background: linear-gradient(90deg, #409eff, #66b1ff);
  border-radius: 3px;
}

.brand-card-rate {
  color: #67c23a;
  font-size: 14px;
  font-weight: 600;
}

.brand-footer {
  margin-top: 28px;
  display: flex;
  gap: 32px;
  font-size: 12px;
  color: #6f87a3;
}

/* 右侧表单区 */
.form-panel {
  flex: 1 1 44%;
  min-width: 400px;
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px clamp(28px, 4vw, 72px);
}

.form-wrap {
  width: 100%;
  max-width: 440px;
}

.form-title {
  font-size: 28px;
  font-weight: 700;
  color: #1f2d3d;
}

.form-sub {
  margin-top: 8px;
  font-size: 14px;
  color: #909399;
  margin-bottom: 32px;
}

.form-options {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.login-btn {
  width: 100%;
  height: 44px;
  font-size: 16px;
}

.demo-box {
  margin-top: 20px;
  padding: 14px 16px;
  background: #f0f7ff;
  border: 1px solid #d9ecff;
  border-radius: 8px;
}

.demo-box-content {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.demo-text {
  font-size: 13px;
  color: #606266;
}

.demo-accounts {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.demo-account {
  font-size: 12px;
  color: #409eff;
  cursor: pointer;
  padding: 2px 8px;
  border: 1px solid #d9ecff;
  border-radius: 4px;
  background: #fff;
  transition: all 0.2s;
}

.demo-account:hover {
  background: #409eff;
  color: #fff;
}

.agreement {
  margin-top: 24px;
  text-align: center;
  font-size: 12px;
  color: #c0c4cc;
}

/* 响应式 */
@media (max-width: 900px) {
  .brand-panel {
    display: none;
  }
  .form-panel {
    width: 100%;
    min-width: 0;
  }
}
</style>
