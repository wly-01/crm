<template>
  <div class="page">
    <el-row :gutter="16">
      <!-- 左侧个人信息卡片 -->
      <el-col :span="8">
        <el-card shadow="never" class="profile-card">
          <div class="profile-head">
            <el-avatar
              :size="80"
              :src="userInfo.avatar"
              class="profile-avatar"
            >{{ avatarText }}</el-avatar>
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
                  <el-col :span="24">
                    <el-form-item label="头像">
                      <AvatarEditor v-model="draftAvatar" :disabled="saving" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="12">
                    <el-form-item label="员工姓名"><el-input v-model="form.name" placeholder="请输入" /></el-form-item>
                  </el-col>
                  <el-col :span="12">
                    <el-form-item label="员工编码"><el-input v-model="form.employeeNo" disabled /></el-form-item>
                  </el-col>
                  <el-col :span="12">
                    <el-form-item label="手机号码" :error="phoneError"><el-input v-model="form.phone" placeholder="请输入" inputmode="tel" @input="phoneTouched = true" /></el-form-item>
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
                      <el-date-picker v-model="form.birth" type="date" placeholder="请选择" style="width: 100%" value-format="YYYY-MM-DD"  format="YYYY-MM-DD"/>
                    </el-form-item>
                  </el-col>
                  <el-col :span="12">
                    <el-form-item label="所属部门">
                      <el-input v-model="form.department" disabled />
                    </el-form-item>
                  </el-col>
                  <el-col :span="12">
                    <el-form-item label="职务"><el-input v-model="form.position" disabled /></el-form-item>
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
            <el-tab-pane label="登录记录" name="logins">
              <div class="login-history-toolbar">
                <p>从功能启用后开始记录，每页10条。失败记录表示有人使用该账号尝试登录；IP为服务器接收到的连接地址。</p>
                <el-button @click="loadLogins" :loading="loginLoading">刷新</el-button>
              </div>
              <el-alert v-if="loginError" :title="loginError" type="error" :closable="false" />
              <el-table v-loading="loginLoading" :data="loginRows" stripe>
                <el-table-column label="登录时间" min-width="180"><template #default="{row}">{{formatDateTime(row.created_at)}}</template></el-table-column>
                <el-table-column prop="ip" label="IP地址" min-width="150" />
                <el-table-column label="浏览器" min-width="200"><template #default="{row}"><el-tooltip :content="row.browser || '未知'" placement="top"><span>{{loginBrowser(row.browser)}}</span></el-tooltip></template></el-table-column>
                <el-table-column label="登录结果" width="100"><template #default="{row}"><el-tag :type="row.result==='成功'?'success':'danger'">{{row.result}}</el-tag></template></el-table-column>
              </el-table>
              <el-pagination v-model:current-page="loginPage" :total="loginTotal" :page-size="10" layout="total, prev, pager, next" background class="login-history-pager" />
            </el-tab-pane>
          </el-tabs>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import {formatDateTime} from '@/utils/date-time'
import { ref, reactive, computed, watch, onMounted } from 'vue'
import request from '@/utils/request'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'
import { setUser } from '@/utils/auth'
import { useRouter } from 'vue-router'
const router = useRouter()
import { updateProfile, changePassword } from '@/api/auth'
import AvatarEditor from '@/components/AvatarEditor.vue'
import { phoneMessage } from '@/utils/employee-form-validation'
const draftAvatar=ref('')
const savedAvatar=ref('')

const userStore = useUserStore()
const activeTab = ref('basic')
function loginBrowser(agent='') {
  for (const [pattern,name] of [[/Edg(?:e|A|iOS)?\/([\d.]+)/,'Edge'],[/OPR\/([\d.]+)/,'Opera'],[/(?:Chrome|CriOS)\/([\d.]+)/,'Chrome'],[/(?:Firefox|FxiOS)\/([\d.]+)/,'Firefox'],[/Version\/([\d.]+).*Safari/,'Safari']]) {
    const match=agent?.match(pattern)
    if(match)return `${name} ${match[1]}`
  }
  return agent || '未知浏览器'
}
const loginRows=ref([]),loginPage=ref(1),loginTotal=ref(0),loginLoading=ref(false),loginError=ref('')
let loginVersion=0
async function loadLogins(){const version=++loginVersion;loginLoading.value=true;loginError.value='';try{const r=await request.get('/auth/login-history',{params:{page:loginPage.value}});if(version===loginVersion){loginRows.value=r.data.rows;loginTotal.value=r.data.total}}catch{if(version===loginVersion){loginRows.value=[];loginError.value='登录记录加载失败，请重试'}}finally{if(version===loginVersion)loginLoading.value=false}}
watch(activeTab,v=>{if(v==='logins')loadLogins()})
watch(loginPage,loadLogins)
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
const phoneTouched = ref(false)
const phoneSubmitted = ref(false)
const phoneError = computed(() => phoneMessage(form.phone, phoneTouched.value, phoneSubmitted.value))

// 初始化表单数据
const initForm = () => {
  phoneTouched.value = false
  phoneSubmitted.value = false
  draftAvatar.value=userInfo.value.avatar || ''
  savedAvatar.value=draftAvatar.value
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
    remark: userInfo.value.remark || ''
  })
}
initForm()
onMounted(async () => { await userStore.fetchUserInfo(); initForm() })

const saveBasic = async () => {
  if (saving.value) return
  phoneSubmitted.value = true
  if (phoneError.value) {
    ElMessage.warning(phoneError.value)
    return
  }
  saving.value = true
  try {
    const avatarChanged = draftAvatar.value !== savedAvatar.value
    const requestedAvatar = draftAvatar.value
    const res = await updateProfile({
      name: form.name,
      phone: form.phone,
      email: form.email,
      wechat: form.wechat,
      gender: form.gender,
      birth: form.birth,
      remark: form.remark,
      avatar: avatarChanged ? requestedAvatar : undefined
    })
    const userInfo = res.data || res
    if (avatarChanged && userInfo.avatar !== requestedAvatar) {
      ElMessage.error('后端未保存头像，请启动最新后端版本后重试。裁剪预览已保留。')
      return
    }
    userStore.userInfo = { ...userStore.userInfo, ...userInfo }
    setUser(userStore.userInfo)
    initForm()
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
    ElMessage.success('密码修改成功，请重新登录')
    pwdForm.oldPwd = ''
    pwdForm.newPwd = ''
    pwdForm.confirmPwd = ''
    userStore.resetState()
    await router.replace('/login')
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.login-history-pager { margin-top: 20px; justify-content: flex-end; }
.login-history-toolbar {
  display: flex;
  align-items: flex-start;
  gap: 16px;
  margin: 8px 0 16px;
}
.login-history-toolbar p {
  flex: 1;
  min-width: 0;
  margin: 0;
  color: var(--el-text-color-secondary);
  line-height: 1.6;
}
.login-history-toolbar .el-button {
  flex-shrink: 0;
  margin-left: auto;
}
.profile-card { text-align: center; }

.profile-head {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
}

.profile-avatar { background: #409eff; font-size: 30px; }
.profile-avatar:hover { opacity: 0.85; }

.avatar-input-hidden { display: none; }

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
