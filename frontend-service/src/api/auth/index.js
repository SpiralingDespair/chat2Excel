import request from '@/utils/request.js';

// 验证码登录/注册
export function verificationLogin(data) {
  return request({
    url: '/users/auth',
    method: 'post',
    data: {
      email: data.email,
      verificationCode: data.verificationCode,
    },
  });
}

// 密码登录/注册
export function passwordLogin(data) {
  return request({
    url: '/users/auth',
    method: 'post',
    data: {
      username: data.username,
      password: data.password,
    },
  });
}

// 发送验证码
export function sendVerificationCode(email) {
  return request({
    url: '/users/verification-code',
    method: 'post',
    data: { email },
  });
}

// 获取用户信息
export function getUserInfo() {
  return request({
    url: '/users/info',
    method: 'get',
  });
}

// 退出登录
export function logout() {
  return request({
    url: '/users/logout',
    method: 'post',
  });
}

// 修改密码
export function changePassword(data) {
  return request({
    url: '/users/change-password',
    method: 'post',
    data: {
      currentPassword: data.currentPassword,
      newPassword: data.newPassword,
      confirmPassword: data.confirmPassword,
    },
  });
}

