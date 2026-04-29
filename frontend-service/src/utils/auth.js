// 获取token
export function getToken() {
  return localStorage.getItem('authToken');
}

// 设置token
export function setToken(token) {
  localStorage.setItem('authToken', token);
}

// 移除token
export function removeToken() {
  localStorage.removeItem('authToken');
}

// 获取用户信息
export function getUserInfo() {
  const userInfo = localStorage.getItem('userInfo');
  return userInfo ? JSON.parse(userInfo) : null;
}

// 设置用户信息
export function setUserInfo(userInfo) {
  localStorage.setItem('userInfo', JSON.stringify(userInfo));
}

// 移除用户信息
export function removeUserInfo() {
  localStorage.removeItem('userInfo');
}

// 清除所有认证信息
export function clearAuth() {
  removeToken();
  removeUserInfo();
}

