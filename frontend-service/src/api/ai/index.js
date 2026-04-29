import request from '@/utils/request.js';
import { clearAuth } from '@/utils/auth';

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

// 获取大模型提供商列表
export function getLlmProviders() {
  return request({
    url: '/llm/providers/list',
    method: 'get',
  });
}

// 测试大模型连接
export function testLlmProvider(provider) {
  return request({
    url: '/llm/providers/test',
    method: 'post',
    data: { provider },
  });
}

// 获取当前使用的大模型
export function getCurrentLlmProvider() {
  return request({
    url: '/llm/providers/current',
    method: 'get',
  });
}

// 切换大模型
export function switchLlmProvider(provider) {
  // 确保 provider 是字符串类型
  const providerName = typeof provider === 'string' ? provider : String(provider);
  
  return request({
    url: '/llm/providers/switch',
    method: 'post',
    data: { providerName: providerName }, // 传递 JSON 格式
  });
}

// AI聊天流式请求
export function aiChatStream(fileId, userInput) {
  return fetch(
    `${import.meta.env.VITE_API_BASE_URL || '/api/v1'}/ai/chat/stream`,
    {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${localStorage.getItem('authToken')}`,
      },
      body: JSON.stringify({
        fileId,
        userInput,
      }),
    }
  ).then(response => {
    // 检查响应状态码，如果是401或403，处理令牌无效
    if (response.status === 401 || response.status === 403) {
      handleTokenInvalid();
      throw new Error('令牌无效，请重新登录');
    }
    return response;
  });
}

// 发送邮件
export function sendEmail(data) {
  return request({
    url: '/ai/send-email',
    method: 'post',
    data,
  });
}

// 获取AI历史记录
export function getAiHistory(params) {
  return request({
    url: '/ai/requests',
    method: 'get',
    params: {
      pageNum: params.pageNum || 1,
      pageSize: params.pageSize || 20,
      fileId: params.fileId || null,
    },
  });
}

