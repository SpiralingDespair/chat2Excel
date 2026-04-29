// 简单的消息提示工具
let messageContainer = null;

function initMessageContainer() {
  if (!messageContainer) {
    messageContainer = document.createElement('div');
    messageContainer.id = 'message-container';
    messageContainer.style.cssText = `
      position: fixed;
      top: 20px;
      right: 20px;
      z-index: 10000;
      display: flex;
      flex-direction: column;
      gap: 10px;
    `;
    document.body.appendChild(messageContainer);
  }
}

function showMessage(message, type = 'info', duration = 3000) {
  initMessageContainer();
  
  const messageEl = document.createElement('div');
  const colors = {
    success: '#52c41a',
    error: '#ff4d4f',
    warning: '#faad14',
    info: '#1890ff',
  };
  
  messageEl.style.cssText = `
    padding: 12px 20px;
    background: white;
    border-radius: 4px;
    box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
    border-left: 4px solid ${colors[type] || colors.info};
    color: #333;
    font-size: 14px;
    min-width: 200px;
    animation: slideIn 0.3s ease-out;
  `;
  
  messageEl.textContent = message;
  messageContainer.appendChild(messageEl);
  
  setTimeout(() => {
    messageEl.style.animation = 'slideOut 0.3s ease-out';
    setTimeout(() => {
      if (messageEl.parentNode) {
        messageEl.parentNode.removeChild(messageEl);
      }
    }, 300);
  }, duration);
}

// 添加动画样式
if (!document.getElementById('message-styles')) {
  const style = document.createElement('style');
  style.id = 'message-styles';
  style.textContent = `
    @keyframes slideIn {
      from {
        transform: translateX(100%);
        opacity: 0;
      }
      to {
        transform: translateX(0);
        opacity: 1;
      }
    }
    @keyframes slideOut {
      from {
        transform: translateX(0);
        opacity: 1;
      }
      to {
        transform: translateX(100%);
        opacity: 0;
      }
    }
  `;
  document.head.appendChild(style);
}

export default showMessage;

