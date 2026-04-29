<template>
  <div class="history">
    <!-- 文件筛选区域 -->
    <div class="history-filter-section">
      <div class="filter-form">
        <div class="filter-item">
          <label>选择文件：</label>
          <select v-model="selectedFileId" @change="handleFileChange">
            <option :value="null">全部文件</option>
            <option v-for="file in fileList" :key="file.fileId" :value="file.fileId">
              {{ file.fileName }}
            </option>
          </select>
        </div>
      </div>
    </div>
    <!-- 历史记录表格 + 内容列表 -->
    <div class="history-table-container-wrapper">
      <div class="history-table-container">
        <table class="history-table">
          <thead>
            <tr>
              <th>用户输入</th>
              <th>AI响应</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="loading">
              <td colspan="2" class="text-center">加载中...</td>
            </tr>
            <tr v-else-if="historyList.length === 0">
              <td colspan="2" class="text-center">暂无历史记录</td>
            </tr>
            <tr v-else v-for="item in historyList" :key="item.id">
              <td class="user-input-cell">{{ item.userInput }}</td>
              <td class="ai-response-cell" @click="handleResponseClick($event, item)">
                <div v-html="formatAiResponse(item)"></div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
    <!-- 底部分页 -->
    <div class="history-pagination-container">
      <CommonPagination v-model:currentPage="currentPage" v-model:pageSize="pageSize" :total="total"
        :total-pages="totalPages" :page-size-options="[10, 20, 50]" @page-change="changePage"
        @page-size-change="handlePageSizeUpdate" @invalid-jump="handleInvalidJump" />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { getAiHistory } from '@/api/ai';
import { getFileList } from '@/api/file';
import showMessage from '@/utils/message';
import CommonPagination from '@/components/CommonPagination.vue';

const router = useRouter();

// ======= 列表 & 分页状态 =======
const historyList = ref([]);
const loading = ref(false);
const currentPage = ref(1);
const pageSize = ref(20);
const total = ref(0);
const totalPages = ref(1);

// ======= 文件筛选状态 =======
const fileList = ref([]);
const selectedFileId = ref(null);

/**
 * 加载文件列表
 */
const loadFileList = async () => {
  try {
    const res = await getFileList({
      pageNum: 1,
      pageSize: 1000, // 获取所有文件用于下拉选择
      uploadStatus: '1', // 只获取上传成功的文件
    });
    if (res.code === 200) {
      fileList.value = res.data.records || [];
    }
  } catch (error) {
    console.error('加载文件列表失败:', error);
  }
};

/**
 * 拉取 AI 历史记录列表，结合分页与搜索条件。
 */
const loadHistory = async () => {
  loading.value = true;
  try {
    const params = {
      pageNum: currentPage.value,
      pageSize: pageSize.value,
    };
    // 如果选择了文件，添加fileId参数
    if (selectedFileId.value) {
      params.fileId = selectedFileId.value;
    }
    const res = await getAiHistory(params);
    if (res.code === 200) {
      historyList.value = res.data.records || [];
      total.value = res.data.total || 0;
      totalPages.value = res.data.pages || 1;
      currentPage.value = res.data.current || 1;
    }
  } catch (error) {
    showMessage(error.message || '加载历史记录失败', 'error');
  } finally {
    loading.value = false;
  }
};

/**
 * 文件选择变化处理
 */
const handleFileChange = () => {
  currentPage.value = 1; // 重置到第一页
  loadHistory();
};

onMounted(() => {
  loadFileList();
  loadHistory();
});

/** 翻页：校验有效范围后刷新数据 */
const changePage = (page) => {
  if (page >= 1 && page <= totalPages.value) {
    currentPage.value = page;
    loadHistory();
  }
};

/** 切换 pageSize，重置页码并刷新 */
const handlePageSizeUpdate = (size) => {
  pageSize.value = size;
  currentPage.value = 1;
  loadHistory();
};

const handleInvalidJump = ({ max }) => {
  showMessage(`请输入1到${max}之间的页码`, 'error');
};

/**
 * 将 AI 响应渲染为 HTML：识别图表 JSON、错误提示或普通文本。
 * 1. 先解码 HTML 实体，避免被转义。
 * 2. 尝试 JSON.parse，如果是图表数据，则渲染可点击链接。
 * 3. 非图表的记录展示为"操作数据"。
 * 4. 其余情况按错误/普通文本分别处理并转义。
 */
const formatAiResponse = (item) => {
  if (!item.aiResponse) return '';

  let aiResponse = item.aiResponse;

  // 解码HTML实体
  const decodeHtml = (text) => {
    if (!text) return '';
    const textarea = document.createElement('textarea');
    textarea.innerHTML = text;
    return textarea.value;
  };

  aiResponse = decodeHtml(aiResponse);

  // 尝试解析为JSON，判断是否为图表数据
  try {
    const parsedResponse = JSON.parse(aiResponse);

    // 通过检查 chartResponse 的特征字段来判断是否是图表数据
    // chartResponse 包含：chartType, chartData, xlabel, ylabel, chartId, generatedSql 等字段
    if (parsedResponse && (parsedResponse.chartType || parsedResponse.chartData || parsedResponse.chartId)) {
      // 这是图表数据，渲染为可点击的链接
      const chartIcon = `<svg width="16" height="16" viewBox="0 0 16 16" fill="none" xmlns="http://www.w3.org/2000/svg" style="display: inline-block; vertical-align: middle; margin-right: 4px;">
        <rect x="2" y="10" width="2" height="4" fill="#04CB93"/>
        <rect x="6" y="6" width="2" height="8" fill="#FE573B"/>
        <rect x="10" y="4" width="2" height="10" fill="#4B8AF6"/>
      </svg>`;
      return `<a href="javascript:void(0)" class="chart-data-link">${chartIcon}图表数据 (点击查看)</a>`;
    } else {
      // 非图表的JSON数据，展示为"操作数据"
      return `<span class="operation-data">操作数据</span>`;
    }
  } catch (e) {
    // 不是JSON格式，检查是否是错误消息
    if (aiResponse && (aiResponse.startsWith('处理失败:') || aiResponse.startsWith('错误:') || aiResponse.includes('失败'))) {
      // 错误消息，直接显示
      return `<span class="error-message">${escapeHtml(aiResponse)}</span>`;
    }
    // 普通文本响应，展示为"操作数据"
    return `<span class="operation-data">操作数据</span>`;
  }
};

/** 简单的 HTML 转义，防止响应中含有标签 */
const escapeHtml = (text) => {
  const div = document.createElement('div');
  div.textContent = text;
  return div.innerHTML;
};

/**
 * 根据历史记录项跳转到 AI 助手：
 * - 图表数据：通过 query + 自定义事件还原图表
 * - 普通文本：回填用户/AI 对话
 *
 * 步骤：
 * 1. 解码 aiResponse 并尝试 JSON.parse；
 * 2. 根据 isChartData 构造路由 query（携带 chartData 或文本）；
 * 3. router.push 之后用自定义事件通知 AIAssistant 做最终还原。
 */
const jumpToChatFromHistory = (item, isChartData = false) => {
  try {
    const requestId = item.requestId || item.id;
    const fileId = item.fileId;
    const userInput = item.userInput;
    let aiResponse = item.aiResponse;

    // 解码HTML实体
    const decodeHtml = (text) => {
      if (!text) return '';
      const textarea = document.createElement('textarea');
      textarea.innerHTML = text;
      return textarea.value;
    };

    aiResponse = decodeHtml(aiResponse);

    console.log('跳转到对话页面:', { requestId, fileId, userInput, isChartData, aiResponseLength: aiResponse ? aiResponse.length : 0 });

    // 解析AI响应
    let parsedResponse = null;
    try {
      parsedResponse = JSON.parse(aiResponse);
    } catch (e) {
      console.warn('AI响应不是JSON格式:', e);
    }

    // 构建路由参数
    const query = {};
    if (fileId && fileId !== 'null' && fileId !== '') {
      query.fileId = fileId;
    }

    // 如果是图表数据，添加图表数据到query，并标记要显示分析结果tab
    // 通过检查 chartResponse 的特征字段来判断是否是图表数据
    const isChartResponse = parsedResponse && (parsedResponse.chartType || parsedResponse.chartData || parsedResponse.chartId);
    if (isChartData && isChartResponse) {
      query.chartData = encodeURIComponent(JSON.stringify(parsedResponse));
      query.userInput = encodeURIComponent(userInput || '');
      query.showAnalysis = 'true'; // 标记要显示分析结果tab
    } else {
      // 普通文本，标记显示文件预览tab
      query.showPreview = 'true';
      query.userInput = encodeURIComponent(userInput || '');
      query.aiResponse = encodeURIComponent(aiResponse || '');
    }

    // 跳转到AI助手页面
    router.push({
      path: '/ai',
      query
    }).then(() => {
      // 等待路由跳转完成后，通过事件通知AIAssistant组件
      setTimeout(() => {
        // 通过检查 chartResponse 的特征字段来判断是否是图表数据
        const isChartResponse = parsedResponse && (parsedResponse.chartType || parsedResponse.chartData || parsedResponse.chartId);
        if (isChartData && isChartResponse) {
          // 发送自定义事件，通知AIAssistant组件显示图表数据
          window.dispatchEvent(new CustomEvent('showHistoryChart', {
            detail: {
              chartData: parsedResponse,
              userInput: userInput,
              fileId: fileId,
              showAnalysis: true, // 显示分析结果tab
            }
          }));
        } else {
          // 普通文本，显示文件预览tab
          window.dispatchEvent(new CustomEvent('showHistoryChat', {
            detail: {
              userInput: userInput,
              aiResponse: aiResponse,
              fileId: fileId,
              showPreview: true, // 显示文件预览tab
            }
          }));
        }
        showMessage('已跳转到历史对话', 'success', 2000);
      }, 300);
    });

  } catch (error) {
    console.error('跳转到对话页面失败:', error);
    showMessage('跳转失败，请重试', 'error');
  }
};

/** 点击表格响应列：区分 chart link 与普通文本的跳转 */
const handleResponseClick = (event, item) => {
  // 如果点击的是图表数据链接，使用图表数据跳转逻辑
  const link = event.target.closest('.chart-data-link');
  if (link) {
    event.preventDefault();
    event.stopPropagation();
    jumpToChatFromHistory(item, true); // true表示是图表数据
  } else {
    // 点击的是普通文本，也跳转，但tab在文件预览
    jumpToChatFromHistory(item, false); // false表示是普通文本
  }
};
</script>

<style lang="scss" scoped>
.history {
  display: flex;
  flex-direction: column;
  gap: 0;
  width: 100%;
  height: 100%;
  border-radius: 10px;
  background: #fff; // paint_2:8513[1]
}

/* 文件筛选区域 */
.history-filter-section {
  width: 100%;
  padding: 16px 16px 0 16px;
  
  .filter-form {
    display: flex;
    align-items: center;
    gap: 16px;
    
    .filter-item {
      display: flex;
      align-items: center;
      gap: 8px;
      
      label {
        font-size: 14px;
        color: #222222;
        white-space: nowrap;
      }
      
      select {
        padding: 6px 12px;
        border: 1px solid #E5E7EB;
        border-radius: 4px;
        font-size: 14px;
        color: #222222;
        background: #fff;
        min-width: 200px;
        cursor: pointer;
        
        &:focus {
          outline: none;
          border-color: #4B8AF6;
        }
      }
    }
  }
}

/* 历史会话表格卡片：参考设计稿 */
.history-table-container-wrapper {
  width: 100%;
  padding: 16px;
  overflow: hidden;
}

.history-table-container {
  width: 100%;
  height: 100%;
  background: #fff;
  border-radius: 10px; // 设计稿borderRadius
  box-shadow: 0px 0px 10px 0px rgba(0, 0, 0, 0.05); // 设计稿阴影
  overflow: auto;

  .history-table {
    width: 100%;
    border-collapse: collapse;

    thead {

      th {
        padding: 12px 16px;
        height: 36px; // 设计稿表头高度
        text-align: left;
        font-weight: 400;
        font-size: 14px;
        color: #9CA3AF; // paint_2:9414
        border-bottom: 1px solid #E5E7EB; // paint_2:8923
      }
    }

    tbody {
      tr {
        border-bottom: 1px solid #E5E7EB; // paint_2:8923
        height: 50px; // 设计稿行高度

        &:hover {
          background: rgba(0, 0, 0, 0.02);
        }

        &:last-child {
          border-bottom: none;
        }

        td {
          padding: 12px 16px;
          font-size: 14px;
          color: #222222; // paint_2:8439
          word-break: break-word;
          vertical-align: middle;

          &.text-center {
            text-align: center;
            color: #999;
            padding: 40px 16px;
          }

          &.user-input-cell {
            max-width: 400px;
          }

          &.ai-response-cell {
            max-width: 400px;
            cursor: pointer; // 整个单元格可点击
            position: relative;

            // 两行省略效果
            >div {
              display: -webkit-box;
              -webkit-line-clamp: 2; // 显示两行
              line-clamp: 2; // 标准属性
              -webkit-box-orient: vertical;
              overflow: hidden;
              text-overflow: ellipsis;
              word-break: break-word;
              line-height: 1.5;
              max-height: 3em; // 两行的高度（1.5 * 2）
            }

            // AI响应列样式
            :deep(.chart-data-link) {
              color: #4B8AF6; // paint_2:8740
              text-decoration: underline;
              cursor: pointer;
              display: inline-flex;
              align-items: center;
              gap: 4px;
              transition: opacity 0.3s;

              &:hover {
                opacity: 0.8;
              }

              svg {
                flex-shrink: 0;
              }
            }

            :deep(.error-message) {
              color: #FE573B; // paint_2:9091
            }

            :deep(.operation-data) {
              color: #4B8AF6; // paint_2:8740
              font-weight: 500;
            }

            // 鼠标悬停效果
            &:hover {
              background: rgba(75, 138, 246, 0.05);
            }
          }
        }
      }
    }
  }
}

/* 底部分页区域留出空间，具体样式由通用组件控制 */
.history-pagination-container {
  display: flex;
  justify-content: flex-end;
}
</style>
