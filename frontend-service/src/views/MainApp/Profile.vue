<template>
  <div class="profile">
    <div class="section-header">
      <h3>个人中心</h3>
      <div class="section-actions">
        <button
          v-if="canChangePassword"
          class="change-password-btn"
          @click="openChangePasswordModal"
        >
          修改密码
        </button>
        <span v-else class="change-password-hint">邮箱验证码登录暂不支持设置密码</span>
      </div>
    </div>
    <div class="profile-info">
      <div class="info-item">
        <label>用户ID:</label>
        <span>{{ displayUserId }}</span>
      </div>
      <div class="info-item">
        <label>用户名:</label>
        <span>{{ userInfo?.username || '-' }}</span>
      </div>
      <div class="info-item">
        <label>邮箱:</label>
        <span>{{ userInfo?.email || '-' }}</span>
      </div>
      <div class="info-item">
        <label>登录方式:</label>
        <span>{{ loginMethodLabel }}</span>
      </div>
    </div>

    <!-- 修改密码模态框 -->
    <div v-if="showChangePasswordModal" class="modal-overlay" @click="showChangePasswordModal = false">
      <div class="modal-content" @click.stop>
        <div class="modal-header">
          <h3>修改密码</h3>
          <button class="close-btn" @click="showChangePasswordModal = false">&times;</button>
        </div>
        <div class="modal-body">
          <form @submit.prevent="handleChangePassword">
            <div class="form-group">
              <label for="currentPassword">当前密码</label>
              <input 
                type="password" 
                id="currentPassword" 
                v-model="passwordForm.currentPassword" 
                placeholder="请输入当前密码" 
                required 
              />
            </div>
            <div class="form-group">
              <label for="newPassword">新密码</label>
              <input 
                type="password" 
                id="newPassword" 
                v-model="passwordForm.newPassword" 
                placeholder="请输入新密码（6-64字符）" 
                required 
              />
            </div>
            <div class="form-group">
              <label for="confirmPassword">确认新密码</label>
              <input 
                type="password" 
                id="confirmPassword" 
                v-model="passwordForm.confirmPassword" 
                placeholder="请再次输入新密码" 
                required 
              />
            </div>
            <div class="form-actions">
              <button type="button" class="cancel-btn" @click="showChangePasswordModal = false">取消</button>
              <button type="submit" class="submit-btn" :disabled="changingPassword">
                {{ changingPassword ? '修改中...' : '确认修改' }}
              </button>
            </div>
          </form>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue';
import { getUserInfo as getUserInfoApi, changePassword } from '@/api/auth';
import { getUserInfo, setUserInfo } from '@/utils/auth';
import showMessage from '@/utils/message';

const userInfo = ref(null);
const showChangePasswordModal = ref(false);
const changingPassword = ref(false);

const passwordForm = reactive({
  currentPassword: '',
  newPassword: '',
  confirmPassword: '',
});

const normalizeUserInfo = (data = {}, fallback = {}) => {
  if (!data && !fallback) return null;
  const merged = { ...fallback, ...data };
  // 优先使用本地存储的 loginType（登录时已正确设置），其次使用服务器返回的，最后使用 fallback
  const normalized = {
    ...merged,
    id: merged.id || merged.userId || merged.userID || '',
    loginType: fallback.loginType || merged.loginType || '',
  };
  return normalized;
};

const loginTypeValue = computed(() => (userInfo.value?.loginType || '').toLowerCase());

const isVerificationLogin = computed(() =>
  ['verification', 'verification_code', 'email', 'email_code', 'email_verification'].includes(
    loginTypeValue.value
  )
);

const canChangePassword = computed(() => !isVerificationLogin.value);

const loginMethodLabel = computed(() => {
  const type = loginTypeValue.value;
  if (!type) return '-';
  
  // 验证码登录相关类型
  const verificationTypes = ['verification', 'verification_code', 'email', 'email_code', 'email_verification'];
  if (verificationTypes.includes(type)) {
    return '验证码登录';
  }
  
  // 密码登录相关类型
  const passwordTypes = ['password', 'pwd', 'account', 'account_password'];
  if (passwordTypes.includes(type)) {
    return '密码登录';
  }
  
  // 如果都不匹配，返回原始值或默认值
  return userInfo.value?.loginType || '-';
});

const displayUserId = computed(() => userInfo.value?.id || userInfo.value?.userId || userInfo.value?.userID || '-');

const openChangePasswordModal = () => {
  if (!canChangePassword.value) {
    showMessage('当前登录方式不支持修改密码', 'warning');
    return;
  }
  showChangePasswordModal.value = true;
};

/** 拉取服务端最新用户信息 */
const loadUserInfo = async () => {
  try {
    const res = await getUserInfoApi();
    if (res.code === 200 && res.data) {
      const normalized = normalizeUserInfo(res.data, userInfo.value || {});
      userInfo.value = normalized;
      setUserInfo(normalized);
      if (!canChangePassword.value) {
        showChangePasswordModal.value = false;
      }
    }
  } catch (error) {
    showMessage(error.message || '加载用户信息失败', 'error');
  }
};

/** 修改密码：基础校验 + 提交 */
const handleChangePassword = async () => {
  if (!canChangePassword.value) {
    showMessage('当前登录方式不支持修改密码', 'warning');
    return;
  }
  if (passwordForm.newPassword !== passwordForm.confirmPassword) {
    showMessage('两次输入的密码不一致', 'error');
    return;
  }

  if (passwordForm.newPassword.length < 6 || passwordForm.newPassword.length > 64) {
    showMessage('密码长度必须在6-64字符之间', 'error');
    return;
  }

  changingPassword.value = true;
  try {
    await changePassword({
      currentPassword: passwordForm.currentPassword,
      newPassword: passwordForm.newPassword,
      confirmPassword: passwordForm.confirmPassword,
    });
    showMessage('密码修改成功', 'success');
    showChangePasswordModal.value = false;
    passwordForm.currentPassword = '';
    passwordForm.newPassword = '';
    passwordForm.confirmPassword = '';
  } catch (error) {
    showMessage(error.message || '密码修改失败', 'error');
  } finally {
    changingPassword.value = false;
  }
};

onMounted(() => {
  const cachedUserInfo = getUserInfo();
  if (cachedUserInfo) {
    userInfo.value = normalizeUserInfo(cachedUserInfo);
  }
  loadUserInfo();
});
</script>

<style lang="scss" scoped>
.profile {
  background: white;
  border-radius: 8px;
  padding: 24px;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;

  h3 {
    margin: 0;
    font-size: 20px;
    font-weight: 600;
  }

  .section-actions {
    display: flex;
    align-items: center;
    gap: 12px;
  }

  .change-password-btn {
    padding: 8px 16px;
    background: #1890ff;
    color: white;
    border: none;
    border-radius: 4px;
    cursor: pointer;
    font-size: 14px;

    &:hover {
      background: #40a9ff;
    }
  }

  .change-password-hint {
    font-size: 13px;
    color: #9ca3af;
  }
}

.profile-info {
  .info-item {
    display: flex;
    padding: 16px 0;
    border-bottom: 1px solid #f0f0f0;

    &:last-child {
      border-bottom: none;
    }

    label {
      width: 120px;
      color: #595959;
      font-size: 14px;
    }

    span {
      color: #262626;
      font-size: 14px;
    }
  }
}

.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
}

.modal-content {
  background: white;
  border-radius: 8px;
  width: 90%;
  max-width: 500px;

  .modal-header {
    padding: 16px 24px;
    border-bottom: 1px solid #f0f0f0;
    display: flex;
    justify-content: space-between;
    align-items: center;

    h3 {
      margin: 0;
      font-size: 18px;
    }

    .close-btn {
      background: none;
      border: none;
      font-size: 24px;
      cursor: pointer;
      color: #999;

      &:hover {
        color: #333;
      }
    }
  }

  .modal-body {
    padding: 24px;

    .form-group {
      margin-bottom: 20px;

      label {
        display: block;
        margin-bottom: 8px;
        color: #333;
        font-size: 14px;
      }

      input {
        width: 100%;
        padding: 10px 12px;
        border: 1px solid #d9d9d9;
        border-radius: 4px;
        font-size: 14px;

        &:focus {
          outline: none;
          border-color: #1890ff;
        }
      }
    }

    .form-actions {
      display: flex;
      gap: 8px;
      justify-content: flex-end;

      button {
        padding: 8px 16px;
        border: none;
        border-radius: 4px;
        cursor: pointer;
        font-size: 14px;

        &.cancel-btn {
          background: white;
          color: #595959;
          border: 1px solid #d9d9d9;

          &:hover {
            border-color: #1890ff;
            color: #1890ff;
          }
        }

        &.submit-btn {
          background: #1890ff;
          color: white;

          &:hover:not(:disabled) {
            background: #40a9ff;
          }

          &:disabled {
            background: #d9d9d9;
            cursor: not-allowed;
          }
        }
      }
    }
  }
}
</style>

