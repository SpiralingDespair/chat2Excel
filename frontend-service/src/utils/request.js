import axios from 'axios';
import { clearAuth } from '@/utils/auth';

// 创建axios实例
const service = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api/v1',
  // 超时时间调整为 1 小时（单位：毫秒）
  timeout: 60 * 60 * 1000,
});

// 是否正在跳转到登录页，避免重复跳转
let isRedirectingToLogin = false;

/**
 * 处理令牌无效，跳转到登录页
 */
const handleTokenInvalid = () => {
  // 如果正在跳转或已经在登录页，则不再处理
  if (isRedirectingToLogin || window.location.pathname === '/login') {
    return;
  }

  // 标记正在跳转
  isRedirectingToLogin = true;

  // 清除所有认证信息
  clearAuth();

  // 跳转到登录页
  window.location.href = '/login';
};

// 请求拦截器
service.interceptors.request.use(
  (config) => {
    // 从localStorage获取token
    const token = localStorage.getItem('authToken');
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => {
    console.error('请求错误:', error);
    return Promise.reject(error);
  }
);

// 响应拦截器
service.interceptors.response.use(
  (response) => {
    // 如果响应是文件下载，直接返回
    if (response.config.responseType === 'blob') {
      return response;
    }
    
    const res = response.data;
    const requestUrl = response.config.url || '';
    
    // 如果返回的状态码为200，说明接口请求成功
    if (res.code === 200) {
      return res;
    } else {
      // 检查业务层面的令牌无效错误
      const errorMessage = res.message || '';
      
      // 检查是否是令牌解析错误：code 500 且包含 "argument \"content\" is null"
      if (res.code === 500 && errorMessage.includes('argument "content" is null')) {
        handleTokenInvalid();
        return Promise.reject(new Error('令牌无效，请重新登录'));
      }
      
      const isTokenInvalid = 
        errorMessage.includes('令牌无效') ||
        errorMessage.includes('Token无效') ||
        errorMessage.includes('token无效') ||
        errorMessage.includes('令牌已过期') ||
        errorMessage.includes('Token已过期') ||
        errorMessage.includes('token已过期') ||
        errorMessage.includes('未授权') ||
        errorMessage.includes('Unauthorized') ||
        errorMessage.includes('无效的令牌') ||
        errorMessage.includes('令牌过期');
      
      if (isTokenInvalid) {
        handleTokenInvalid();
        return Promise.reject(new Error('令牌无效，请重新登录'));
      }
      
      // 其他状态码，显示错误信息
      console.error('接口错误:', errorMessage || '请求失败');
      return Promise.reject(new Error(errorMessage || '请求失败'));
    }
  },
  (error) => {
    console.error('响应错误:', error);
    
    // 处理HTTP状态码401、403未授权错误
    if (error.response) {
      const status = error.response.status;
      if (status === 401 || status === 403) {
        handleTokenInvalid();
        return Promise.reject(new Error('令牌无效，请重新登录'));
      }
    }
    
    // 处理网络错误或其他错误
    return Promise.reject(error);
  }
);

export default service;

