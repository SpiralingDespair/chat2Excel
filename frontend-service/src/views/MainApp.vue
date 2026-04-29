<template>
  <div class="main-app">
    <!-- 侧边栏：应用导航和折叠按钮 -->
    <aside class="sidebar" :class="{ collapsed: sidebarCollapsed }" id="sidebar">
      <div class="logo-container">
        <img src="@/assets/image/logo.svg" alt="logo" class="logo" />
      </div>
      <nav class="nav-menu">
        <ul class="nav-list">
          <li>
            <router-link to="/file" class="nav-item" active-class="active">
              <i class="nav-icon">
                <img src="@/assets/image/documentMIcon.svg" alt="file" class="file-icon" />
              </i>
              <span class="nav-text" v-show="!sidebarCollapsed">文件管理</span>
            </router-link>
          </li>
          <li>
            <router-link to="/ai" class="nav-item" active-class="active">
              <i class="nav-icon">
                <img src="@/assets/image/AIMIcon.svg" alt="ai" class="ai-icon" />
              </i>
              <span class="nav-text" v-show="!sidebarCollapsed">AI助手</span>
            </router-link>
          </li>
          <li>
            <router-link to="/history" class="nav-item" active-class="active">
              <i class="nav-icon">
                <img src="@/assets/image/historyIcon.svg" alt="history" class="history-icon" />
              </i>
              <span class="nav-text" v-show="!sidebarCollapsed">历史记录</span>
            </router-link>
          </li>
          <li>
            <router-link to="/profile" class="nav-item" active-class="active">
              <i class="nav-icon">
                <img src="@/assets/image/userIcon.svg" alt="setting" class="setting-icon" />
              </i>
              <span class="nav-text" v-show="!sidebarCollapsed">个人中心</span>
            </router-link>
          </li>
        </ul>
      </nav>
      <button class="toggle-sidebar-btn" @click="toggleSidebar" :title="sidebarCollapsed ? '展开侧边栏' : '收起侧边栏'">
        <span class="toggle-icon">{{ sidebarCollapsed ? '»' : '«' }}</span>
      </button>
    </aside>

    <!-- 主内容区域：顶部信息 + 页面内容 -->
    <main class="app-main">
      <div class="main-content-wrapper">
        <div class="top-bar">
          <div class="page-title">
            <span class="title-icon">
              <img src="@/assets/image/listIcon.svg" alt="file" class="file-icon" />
            </span>
            <span class="title-text">{{ pageTitle }}</span>
          </div>
          <div class="user-info">
            <span class="user-name">{{ userInfo?.name || userInfo?.username || userInfo?.email || '用户' }}</span>
            <button class="logout-btn" @click="handleLogout">退出登录</button>
          </div>
        </div>
        <div class="content">
          <router-view />
        </div>
      </div>
    </main>
  </div>
</template>

<script setup>
import { ref, onMounted, computed, onBeforeUnmount } from 'vue';
import { useRouter, useRoute } from 'vue-router';
import { logout, getUserInfo as getUserInfoApi } from '@/api/auth';
import { getUserInfo, clearAuth, setUserInfo } from '@/utils/auth';
import showMessage from '@/utils/message';
import eventBus from '@/utils/eventBus';

// ---------- 基础路由与状态 ----------
const router = useRouter();
const route = useRoute();
const userInfo = ref(null);
const sidebarCollapsed = ref(false);

// ---------- 计算属性：根据路由 meta 动态设置顶部标题 ----------
const pageTitle = computed(() => {
  return route.meta?.title || '文件上传';
});

// ---------- 加载用户信息的函数：从后端API获取 ----------
const loadUserInfo = async () => {
  try {
    const res = await getUserInfoApi();
    if (res.code === 200 && res.data) {
      userInfo.value = res.data;
      // 同时更新本地存储
      setUserInfo(res.data);
    } else {
      // 如果API调用失败，尝试从本地存储读取
      const cachedInfo = getUserInfo();
      if (cachedInfo) {
        userInfo.value = cachedInfo;
      }
    }
  } catch (error) {
    console.error('获取用户信息失败:', error);
    // 如果API调用失败，尝试从本地存储读取
    const cachedInfo = getUserInfo();
    if (cachedInfo) {
      userInfo.value = cachedInfo;
    }
  }
};

// ---------- 处理用户信息更新事件：登录成功后重新从后端获取 ----------
const handleUserInfoUpdate = async () => {
  await loadUserInfo();
};

// ---------- 生命周期：初始化用户信息 & 侧边栏折叠状态 ----------
onMounted(() => {
  loadUserInfo();
  const saved = localStorage.getItem('sidebarCollapsed');
  if (saved === 'true') {
    sidebarCollapsed.value = true;
  }
  // 监听用户信息更新事件
  eventBus.on('userInfoUpdated', handleUserInfoUpdate);
});

// ---------- 组件卸载时移除事件监听 ----------
onBeforeUnmount(() => {
  eventBus.off('userInfoUpdated', handleUserInfoUpdate);
});

// ---------- 侧边栏折叠切换 ----------
const toggleSidebar = () => {
  sidebarCollapsed.value = !sidebarCollapsed.value;
  localStorage.setItem('sidebarCollapsed', sidebarCollapsed.value.toString());
};

// ---------- 登出逻辑：二次确认 + API + 清理本地状态 ----------
const handleLogout = async () => {
  const confirmed = window.confirm('确定要退出登录吗？');
  if (!confirmed) return;
  try {
    await logout();
  } catch (error) {
    console.error('退出登录失败:', error);
  } finally {
    clearAuth();
    showMessage('已退出登录', 'success', 1500);
    router.push('/login');
  }
};
</script>

<style lang="scss" scoped>
.main-app {
  display: flex;
  height: 100vh;
  background-color: #f7faff; // paint_2:8217
  overflow: hidden;
}

.sidebar {
  width: 256px; // 设计稿宽度
  background: #F7FAFF; // paint_2:8513[0]
  border-right: 1px solid rgba(0, 0, 0, 0); // paint_2:8411
  display: flex;
  flex-direction: column;
  position: relative;
  transition: width 0.3s;
  flex-shrink: 0;

  &.collapsed {
    width: 64px;

    .nav-menu {
      width: 32px;
      margin-left: 16px;
    }
  }

  .logo-container {
    width: 223px;
    height: 30px;
    margin: 12px 0 0 16px; // 设计稿位置
    display: flex;
    align-items: center;

    .logo {
      width: 122.74px; // 设计稿logo宽度
      height: 30px; // 设计稿logo高度
      object-fit: contain;
    }
  }

  &.collapsed {
    .logo-container {
      width: 32px;
      margin-left: 16px;

      .logo {
        width: 100%;
      }
    }
  }

  .nav-menu {
    width: 223px;
    margin: 28px 0 0 16px; // 设计稿位置：70px - 42px(logo高度+margin) = 28px
    flex: 1;
    overflow-y: auto;
    overflow-x: hidden;

    .nav-list {
      list-style: none;
      padding: 0;
      margin: 0;
      display: flex;
      flex-direction: column;
      gap: 4px; // 设计稿间距

      li {
        width: 100%;
      }
    }

    .nav-item {
      display: flex;
      align-items: center;
      padding: 0 16px; // 设计稿padding
      height: 46px; // 设计稿高度
      color: #222222; // paint_2:8230
      text-decoration: none;
      transition: all 0.3s;
      border-radius: 12px; // 设计稿borderRadius
      gap: 6px; // 图标和文字间距

      .nav-icon {
        width: 24px;
        height: 24px;
        flex-shrink: 0;
        display: block;
      }

      .nav-text {
        font-size: 14px;
        white-space: nowrap;
        color: #222222; // paint_2:8230
      }

      &:hover {
        background: rgba(0, 0, 0, 0.04);
      }

      &.active {
        background: #ffffff; // paint_2:8245
        color: #222222; // paint_2:8461
      }
    }
  }

  .toggle-sidebar-btn {
    position: absolute;
    bottom: 16px;
    right: 16px;
    padding: 4px 8px;
    background: transparent;
    border: 1px solid #d9d9d9;
    border-radius: 4px;
    cursor: pointer;
    color: #595959;
    transition: all 0.3s;

    &:hover {
      border-color: #1890ff;
      color: #1890ff;
    }

    .toggle-icon {
      font-size: 12px;
    }
  }
}

.app-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  background-color: #F7FAFF; // paint_2:8513[0]
}

.main-content-wrapper {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.top-bar {
  width: 100%;
  height: 40px; // 设计稿高度
  background: #F7FAFF; // paint_2:8513[1]
  border-bottom: 1px solid rgba(0, 0, 0, 0); // paint_2:8619
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px; // 设计稿padding
  box-shadow: 0px 2px 3px 0px rgba(0, 0, 0, 0.04); // effect_2:8621
  flex-shrink: 0;

  .page-title {
    display: flex;
    align-items: end;
    gap: 6px;
    height: 20px;

    .title-icon {
      width: 16px;
      height: 16px;
      display: flex;
      align-items: center;
      justify-content: center;
      flex-shrink: 0;

      // 图标可以通过背景图或SVG实现，设计图中是文件上传图标
      img {
        width: 100%;
        height: 100%;
        object-fit: contain;
      }
    }

    .title-text {
      font-size: 14px;
      color: #606266; // paint_2:8269
      line-height: 20px;
      white-space: nowrap;
    }
  }

  .user-info {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 4px 12px;
    border-radius: 999px;
    background: rgba(31, 41, 55, 0.04);
    border: 1px solid rgba(99, 102, 241, 0.15);
    height: 30px;

    .user-name {
      font-size: 14px;
      color: #374151;
      font-weight: 500;
      white-space: nowrap;
    }

    .logout-btn {
      padding: 4px 12px;
      background: #f87171;
      color: #fff;
      border: none;
      border-radius: 12px;
      cursor: pointer;
      font-size: 12px;
      transition: background 0.2s, transform 0.2s;
      white-space: nowrap;

      &:hover {
        background: #ef4444;
        transform: translateY(-1px);
      }
    }
  }
}

.content {
  flex: 1;
  width: 100%;
  overflow: auto;
  padding: 16px 16px 16px 0; // 设计稿padding: relativeY:50, relativeX:40
  min-width: 0;
  background-color: #F7FAFF; // paint_2:8513[0]
  border-radius: 10px; // 设计稿borderRadius
}
</style>
