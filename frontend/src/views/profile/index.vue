<template>
  <div class="page">
    <el-row :gutter="16">
      <!-- 左侧个人信息卡片 -->
      <el-col :span="8">
        <el-card shadow="never" class="profile-card">
          <div class="profile-head">
            <el-avatar :size="80" class="profile-avatar">{{ avatarText }}</el-avatar>
            <div class="profile-name">{{ userInfo.name }}</div>
            <div class="profile-no">员工编号：{{ userInfo.employeeNo }}</div>
            <div class="profile-dept">{{ userInfo.department }}</div>
          </div>
          <el-divider />
          <div class="profile-info">
            <div class="info-item">
              <span class="info-label">手机号</span>
              <span class="info-value">{{ userInfo.phone || '-' }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">邮箱</span>
              <span class="info-value">{{ userInfo.email || '-' }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">微信</span>
              <span class="info-value">{{ userInfo.wechat || '-' }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">性别</span>
              <span class="info-value">{{ userInfo.gender || '-' }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">出生日期</span>
              <span class="info-value">{{ userInfo.birth || '-' }}</span>
            </div>
          </div>
        </el-card>
      </el-col>

      <!-- 右侧编辑表单 -->
      <el-col :span="16">
        <el-card shadow="never">
          <el-tabs v-model="activeTab">
            <!-- 基础信息 -->
            <el-tab-pane label="基础信息" name="basic">
              <el-form :model="form" label-width="90px" class="edit-form">
                <el-row :gutter="20">
                  <el-col :span="12">
                    <el-form-item label="员工姓名"><el-input v-model="form.name" placeholder="请输入" /></el-form-item>
                  </el-col>
                  <el-col :span="12">
                    <el-form-item label="员工编码"><el-input v-model="form.employeeNo" disabled /></el-form-item>
                  </el-col>
                  <el-col :span="12">
                    <el-form-item label="手机号码"><el-input v-model="form.phone" placeholder="请输入" /></el-form-item>
                  </el-col>
                  <el-col :span="12">
                    <el-form-item label="邮箱"><el-input v-model="form.email" placeholder="请输入" /></el-form-item>
                  </el-col>
                  <el-col :span="12">
                    <el-form-item label="微信"><el-input v-model="form.wechat" placeholder="请输入" /></el-form-item>
                  </el-col>
                  <el-col :span="12">
                    <el-form-item label="性别">
                      <el-select v-model="form.gender" placeholder="请选择" style="width: 100%">
                        <el-option label="男" value="男" />
                        <el-option label="女" value="女" />
                      </el-select>
                    </el-form-item>
                  </el-col>
                  <el-col :span="12">
                    <el-form-item label="出生日期">
                      <el-date-picker v-model="form.birth" type="date" placeholder="请选择" style="width: 100%" value-format="YYYY-MM-DD" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="12">
                    <el-form-item label="所属部门">
                      <el-input v-model="form.department" disabled />
                    </el-form-item>
                  </el-col>
                  <el-col :span="12">
                    <el-form-item label="职务"><el-input v-model="form.position" placeholder="请输入" /></el-form-item>
                  </el-col>
                  <el-col :span="24">
                    <el-form-item label="备注">
                      <el-input v-model="form.remark" type="textarea" :rows="3" placeholder="请输入" />
                    </el-form-item>
                  </el-col>
                </el-row>
                <div class="form-actions">
                  <el-button type="primary" :loading="saving" @click="saveBasic">保存</el-button>
                </div>
              </el-form>
            </el-tab-pane>

            <!-- 修改密码 -->
            <el-tab-pane label="修改密码" name="password">
              <el-form :model="pwdForm" label-width="90px" class="edit-form">
                <el-form-item label="原密码">
                  <el-input v-model="pwdForm.oldPwd" type="password" placeholder="请输入原密码" show-password />
                </el-form-item>
                <el-form-item label="新密码">
                  <el-input v-model="pwdForm.newPwd" type="password" placeholder="请输入新密码" show-password />
                </el-form-item>
                <el-form-item label="确认密码">
                  <el-input v-model="pwdForm.confirmPwd" type="password" placeholder="请再次输入新密码" show-password />
                </el-form-item>
                <div class="form-actions">
                  <el-button type="primary" :loading="saving" @click="savePwd">保存</el-button>
                </div>
              </el-form>
            </el-tab-pane>
          </el-tabs>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'
import { setUser } from '@/utils/auth'
import { updateProfile, changePassword } from '@/api/auth'

const userStore = useUserStore()
const activeTab = ref('basic')
const saving = ref(false)

const userInfo = computed(() => userStore.userInfo || {})

const avatarText = computed(() => {
  const name = userInfo.value.name || 'U'
  return name.slice(0, 1)
})

const form = reactive({
  name: '', employeeNo: '', phone: '', email: '', wechat: '',
  gender: '', birth: '', department: '', position: '', remark: ''
})

const pwdForm = reactive({ oldPwd: '', newPwd: '', confirmPwd: '' })

// 初始化表单数据
const initForm = () => {
  Object.assign(form, {
    name: userInfo.value.name || '',
    employeeNo: userInfo.value.employeeNo || '',
    phone: userInfo.value.phone || '',
    email: userInfo.value.email || '',
    wechat: userInfo.value.wechat || '',
    gender: userInfo.value.gender || '',
    birth: userInfo.value.birth || '',
    department: userInfo.value.department || '',
    position: userInfo.value.position || '',
    remark: ''
  })
}
initForm()

const saveBasic = async () => {
  saving.value = true
  try {
    const res = await updateProfile({
      name: form.name,
      phone: form.phone,
      email: form.email,
      wechat: form.wechat,
      gender: form.gender,
      birth: form.birth,
      position: form.position
    })
    const userInfo = res.data || res
    userStore.userInfo = { ...userStore.userInfo, ...userInfo }
    setUser(userStore.userInfo)
    ElMessage.success('个人信息已保存')
  } finally {
    saving.value = false
  }
}

const savePwd = async () => {
  if (!pwdForm.oldPwd || !pwdForm.newPwd || !pwdForm.confirmPwd) {
    ElMessage.warning('请填写完整密码信息')
    return
  }
  if (pwdForm.newPwd !== pwdForm.confirmPwd) {
    ElMessage.error('两次输入的新密码不一致')
    return
  }
  saving.value = true
  try {
    await changePassword({
      oldPassword: pwdForm.oldPwd,
      newPassword: pwdForm.newPwd
    })
    ElMessage.success('密码修改成功')
    pwdForm.oldPwd = ''
    pwdForm.newPwd = ''
    pwdForm.confirmPwd = ''
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.profile-card { text-align: center; }

.profile-head {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
}

.profile-avatar { background: #409eff; font-size: 30px; }

.profile-name { font-size: 20px; font-weight: 700; color: #1f2d3d; margin-top: 8px; }
.profile-no { font-size: 13px; color: #909399; }
.profile-dept { font-size: 13px; color: #409eff; }

.profile-info { text-align: left; }

.info-item {
  display: flex;
  justify-content: space-between;
  padding: 10px 0;
  border-bottom: 1px solid #f0f2f5;
}

.info-item:last-child { border-bottom: none; }

.info-label { font-size: 13px; color: #909399; }
.info-value { font-size: 13px; color: #303133; }

.edit-form { max-width: 560px; }

.form-actions {
  margin-top: 8px;
  padding-left: 90px;
}
</style>
