<template>
  <div class="login-root">
    <!-- 背景层：按设计稿的浅色底 + 背景图 -->
    <div class="login-bg"></div>

    <!-- 内容布局：卡片偏右对齐 -->
    <div class="login-layout">
      <section class="login-card">
        <!-- 顶部 Logo -->
        <div class="card-logo-row">
          <div class="card-logo">
            <img src="@/assets/image/logo.svg" alt="logo">
          </div>
        </div>

        <!-- 标题区域：Chat2Excel + 副标题 -->
        <div class="card-title-group">
          <h1 class="card-title">Chat2Excel</h1>
          <p class="card-subtitle">让数据处理变得简单自然</p>
        </div>

        <!-- 登录方式切换：下划线 Tab，样式与设计稿一致 -->
        <div class="card-tabs">
          <div class="card-tab" :class="{ active: activeTab === 'verification' }" @click="activeTab = 'verification'">
            验证码登录
          </div>
          <div class="card-tab" :class="{ active: activeTab === 'password' }" @click="activeTab = 'password'">
            密码登录
          </div>
          <div class="card-tabs-line">
            <div class="card-tabs-active" :class="activeTab === 'password' ? 'right' : 'left'"></div>
          </div>
        </div>

        <!-- 验证码登录表单：保持原有交互逻辑 -->
        <form v-show="activeTab === 'verification'" class="form" @submit.prevent="handleVerificationLogin">
          <div class="form-group">
            <label for="email">邮箱</label>
            <div class="field-wrapper">
              <input type="text" id="email" v-model="verificationForm.email" placeholder="请输入邮箱" required />
            </div>
          </div>
          <div class="form-group">
            <label for="verificationCode">验证码</label>
            <div class="field-wrapper verification-group">
              <input type="text" id="verificationCode" v-model="verificationForm.verificationCode" placeholder="请输入验证码"
                required />
              <button type="button" class="send-code-btn" :disabled="countdown > 0" @click="sendVerificationCode">
                {{ countdown > 0 ? `${countdown}秒后重试` : '发送验证码' }}
              </button>
            </div>
          </div>
          <button type="submit" class="primary-btn" :disabled="loading">
            {{ loading ? '登录中...' : '登录/注册' }}
          </button>
        </form>

        <!-- 密码登录表单：保持原有交互逻辑 -->
        <form v-show="activeTab === 'password'" class="form" @submit.prevent="handlePasswordLogin">
          <div class="form-group">
            <label for="username">用户名</label>
            <div class="field-wrapper">
              <input type="text" id="username" v-model="passwordForm.username" placeholder="请输入用户名" required />
            </div>
          </div>
          <div class="form-group">
            <label for="password">密码</label>
            <div class="field-wrapper">
              <input type="password" id="password" v-model="passwordForm.password" placeholder="请输入密码" required />
            </div>
          </div>
          <button type="submit" class="primary-btn" :disabled="loading">
            {{ loading ? '登录中...' : '登录/注册' }}
          </button>
        </form>

        <div class="agreement">
          登录即表示同意<a href="#" class="link">《用户协议》</a>和<a href="#" class="link">《个人信息保护政策》</a>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue';
import { useRouter } from 'vue-router';
import { verificationLogin, passwordLogin, sendVerificationCode as sendCode, getUserInfo as getUserInfoApi } from '@/api/auth';
import { setToken, setUserInfo } from '@/utils/auth';
import showMessage from '@/utils/message';
import eventBus from '@/utils/eventBus';

const router = useRouter();

// ======== UI 状态 ========
const activeTab = ref('verification');
const loading = ref(false);
const countdown = ref(0);

const verificationForm = reactive({
  email: '',
  verificationCode: '',
});

const passwordForm = reactive({
  username: '',
  password: '',
});

const LOGIN_TYPE = {
  VERIFICATION: 'verification_code',
  PASSWORD: 'password',
};

const normalizeUserInfoBeforeStore = (data = {}, loginType = '') => {
  if (!data) return null;
  const normalized = {
    ...data,
    id: data.id || data.userId || data.userID || '',
    loginType: loginType || data.loginType || '',
  };
  if (!normalized.username && normalized.email) {
    normalized.username = normalized.email;
  }
  return normalized;
};

/**
 * 发送邮箱验证码，成功后开启倒计时。
 * - 校验邮箱是否填写；
 * - 调用接口并提示用户；
 * - 启动 60s 倒计时限制频率。
 */
const sendVerificationCode = async () => {
  if (!verificationForm.email) {
    showMessage('请输入邮箱', 'error');
    return;
  }

  try {
    await sendCode(verificationForm.email);
    showMessage('验证码已发送', 'success');
    startCountdown();
  } catch (error) {
    showMessage(error.message || '发送验证码失败', 'error');
  }
};

/** 控制“发送验证码”倒计时按钮文案 */
const startCountdown = () => {
  countdown.value = 60;
  const timer = setInterval(() => {
    countdown.value--;
    if (countdown.value <= 0) {
      clearInterval(timer);
    }
  }, 1000);
};

/**
 * 验证码登录提交：
 * 1. 校验必要字段；
 * 2. 调用登录接口并持久化 token；
 * 3. 调用后端接口获取用户信息；
 * 4. 根据 isNewUser 决定提示文案后跳转首页。
 */
const handleVerificationLogin = async () => {
  if (!verificationForm.email || !verificationForm.verificationCode) {
    showMessage('请填写完整信息', 'error');
    return;
  }

  loading.value = true;
  try {
    const res = await verificationLogin(verificationForm);
    if (res.code === 200) {
      setToken(res.data.token);
      showMessage(res.data.isNewUser ? '注册并登录成功' : '登录成功', 'success', 1500);
      
      // 登录成功后，调用后端接口获取用户信息
      try {
        const userInfoRes = await getUserInfoApi();
        if (userInfoRes.code === 200 && userInfoRes.data) {
          const normalizedUser = normalizeUserInfoBeforeStore(userInfoRes.data, LOGIN_TYPE.VERIFICATION);
          setUserInfo(normalizedUser);
          // 触发用户信息更新事件
          eventBus.emit('userInfoUpdated');
        }
      } catch (error) {
        console.error('获取用户信息失败:', error);
        // 如果获取用户信息失败，使用登录接口返回的数据
        const normalizedUser = normalizeUserInfoBeforeStore(res.data, LOGIN_TYPE.VERIFICATION);
        setUserInfo(normalizedUser);
        eventBus.emit('userInfoUpdated');
      }
      
      router.push('/');
    }
  } catch (error) {
    showMessage(error.message || '登录失败', 'error');
  } finally {
    loading.value = false;
  }
};

/**
 * 密码登录提交：
 * 1. 校验必要字段；
 * 2. 调用登录接口并持久化 token；
 * 3. 调用后端接口获取用户信息；
 * 4. 根据 isNewUser 决定提示文案后跳转首页。
 */
const handlePasswordLogin = async () => {
  if (!passwordForm.username || !passwordForm.password) {
    showMessage('请填写完整信息', 'error');
    return;
  }

  loading.value = true;
  try {
    const res = await passwordLogin(passwordForm);
    if (res.code === 200) {
      setToken(res.data.token);
      showMessage(res.data.isNewUser ? '注册并登录成功' : '登录成功', 'success', 1500);
      
      // 登录成功后，调用后端接口获取用户信息
      try {
        const userInfoRes = await getUserInfoApi();
        if (userInfoRes.code === 200 && userInfoRes.data) {
          const normalizedUser = normalizeUserInfoBeforeStore(userInfoRes.data, LOGIN_TYPE.PASSWORD);
          setUserInfo(normalizedUser);
          // 触发用户信息更新事件
          eventBus.emit('userInfoUpdated');
        }
      } catch (error) {
        console.error('获取用户信息失败:', error);
        // 如果获取用户信息失败，使用登录接口返回的数据
        const normalizedUser = normalizeUserInfoBeforeStore(res.data, LOGIN_TYPE.PASSWORD);
        setUserInfo(normalizedUser);
        eventBus.emit('userInfoUpdated');
      }
      
      router.push('/');
    }
  } catch (error) {
    showMessage(error.message || '登录失败', 'error');
  } finally {
    loading.value = false;
  }
};
</script>

<style lang="scss" scoped>
.login-root {
  min-height: 100vh;
  background-color: #f7faff; // paint_2:8217
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  font-family: 'HarmonyOS Sans SC', -apple-system, BlinkMacSystemFont, 'Segoe UI', system-ui,
    sans-serif;
  overflow: hidden;
}

.login-bg {
  position: absolute;
  inset: 0;
  background:
    url('/src/assets/image/loginBg.png') center/cover no-repeat;
  opacity: 0.9;
  pointer-events: none;
}

.login-layout {
  position: relative;
  width: 100%;
  max-width: 1200px;
  padding: 40px 80px;
  display: flex;
  justify-content: flex-end; // 卡片靠右
  box-sizing: border-box;
}

.login-card {
  width: 530px; // 设计稿宽度
  min-height: 671px; // 设计稿高度
  background-color: #ffffff; // paint_2:02112
  border-radius: 10px;
  box-shadow: 0 18px 40px rgba(15, 23, 42, 0.16);
  padding: 30px 70px 40px;
  box-sizing: border-box;
  position: relative;
}

.card-logo-row {
  height: 46px;
  margin-bottom: 24px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.card-logo {
  width: 160px;
  height: 39px;
  background-image: url('https://image-resource.mastergo.com/89423623916277/89423635450674/a48adf9cabd685e629279d875438e710.png');
  background-size: contain;
  background-repeat: no-repeat;
  background-position: left center;
}

.card-title-group {
  margin-bottom: 32px;
  text-align: center;
}

.card-title {
  font-size: 34px; // font_2:09671
  font-weight: 500;
  color: #222222; // paint_2:8439
  margin: 0 0 10px;
}

.card-subtitle {
  font-size: 16px; // font_2:9412
  color: #999999; // paint_2:9018
  margin: 0;
}

.card-tabs {

  padding: 0 47px;
  position: relative;
  margin-top: 32px;
  margin-bottom: 32px;
  width: 390px;
  display: flex;
  justify-content: space-between;
  font-size: 16px;
  color: #222222;
}

.card-tab {
  cursor: pointer;
  user-select: none;
}

.card-tab.active {
  color: #222222;
  font-weight: 600;
}

.card-tabs-line {
  position: absolute;
  left: 0;
  right: 0;
  bottom: -8px;
  height: 3px;
  background-color: #d8d8d8; // 矩形 434
  border-radius: 999px;
  overflow: hidden;
}

.card-tabs-active {
  position: absolute;
  top: 0;
  width: 195px;
  height: 3px;
  background-color: #4b8af6; // paint_2:8740
  border-radius: 999px;
  transition: transform 0.25s ease;
}

.card-tabs-active.left {
  transform: translateX(0);
}

.card-tabs-active.right {
  transform: translateX(195px);
}

.form {
  width: 390px; // 与设计输入区宽度一致

  .form-group {
    margin-bottom: 24px;

    label {
      display: block;
      font-size: 20px; // font_2:09649
      color: #222222;
      margin-bottom: 8px;
    }

    .field-wrapper {
      position: relative;
      height: 50px;
      border-radius: 8px;
      border: 1px solid #e5e7eb; // 默认边框（密码框）
      background-color: #ffffff;
      display: flex;
      align-items: center;
      padding: 0 16px;
      box-sizing: border-box;

      input {
        width: 100%;
        border: none;
        outline: none;
        font-size: 14px; // font_2:02089 / 09710
        color: #111827;

        &::placeholder {
          color: #999999;
        }
      }

      &:focus-within {
        border-color: rgba(59, 130, 246, 0.6); // paint_2:09686
      }
    }

    .verification-group {
      display: flex;
      padding-right: 0;

      input {
        flex: 1;
      }

      .send-code-btn {
        margin-left: 8px;
        height: 34px;
        padding: 0 12px;
        border-radius: 8px;
        border: none;
        background-color: #ffffff;
        color: #4b8af6;
        font-size: 13px;
        white-space: nowrap;
        cursor: pointer;
        transition: background-color 0.2s, color 0.2s;


        &:disabled {
          border-color: #e5e7eb;
          color: #999999;
          cursor: not-allowed;
        }
      }
    }
  }
}

.primary-btn {
  width: 390px;
  height: 54px;
  margin-top: 12px;
  background-color: #4b8af6; // paint_2:8740
  border-radius: 8px;
  border: 1px solid rgba(59, 130, 246, 0.2);
  color: #ffffff;
  font-size: 16px; // font_2:09665
  font-weight: 500;
  cursor: pointer;
  box-shadow: 0 12px 25px rgba(75, 138, 246, 0.45);
  display: flex;
  align-items: center;
  justify-content: center;
  transition: background-color 0.2s, transform 0.1s, box-shadow 0.2s;

  &:hover:not(:disabled) {
    background-color: #3b82f6;
    transform: translateY(-1px);
    box-shadow: 0 16px 35px rgba(55, 115, 245, 0.55);
  }

  &:disabled {
    background-color: #9ca3af;
    box-shadow: none;
    cursor: not-allowed;
  }
}

.agreement {
  margin-top: 18px;
  font-size: 12px;
  color: #999999;

  .link {
    color: #4b8af6;
    text-decoration: none;

    &:hover {
      text-decoration: underline;
    }
  }
}

@media (max-width: 960px) {
  .login-layout {
    justify-content: center;
    padding: 24px 16px;
  }

  .login-card {
    width: 100%;
    max-width: 530px;
    padding: 24px 24px 32px;
  }

  .form,
  .primary-btn {
    width: 100%;
  }

  .card-tabs,
  .card-tabs-line {
    width: 100%;
  }

  .card-tabs-active.right {
    transform: translateX(50%);
  }
}
</style>
