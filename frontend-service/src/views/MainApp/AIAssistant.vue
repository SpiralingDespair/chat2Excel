<template>
  <div class="ai-assistant">
    <!-- 左侧主体区域：数据选择、预览与分析 -->
    <div class="ai-left-section">
      <div class="left-wrap">
        <div class="section-header ai-section-header">
          <div class="ai-controls">
            <el-select v-model="selectedLlm" @change="handleLlmChange" class="llm-select" placeholder="请选择大模型"
              clearable>
              <el-option v-for="provider in llmProviders" :key="provider.name"
                :label="`${provider.description || provider.name} (${provider.available ? '可用' : '不可用'})`"
                :value="provider.name" :disabled="!provider.available">
              </el-option>
            </el-select>

            <el-select v-model="selectedFileId" @change="handleFileChange" class="file-select" placeholder="请选择要分析的文件"
              clearable>
              <el-option v-for="file in displayFileList" :key="file.fileId" :label="file.displayName"
                :value="String(file.fileId)">
              </el-option>
            </el-select>

          </div>
          <div class="ai-controls-actions">
            <button class="action-btn refresh-btn" @click="refreshLists">
              刷新列表
            </button>
            <button
              class="action-btn restore-btn"
              :disabled="!selectedFileId || restoreLoading"
              @click="handleRestoreFile"
            >
              {{ restoreLoading ? '复原中...' : '一键复原' }}
            </button>
            <div class="current-model-status" :class="llmStatus.indicator">
              <span class="status-indicator" :class="llmStatus.indicator"></span>
              <span class="status-text">{{ llmStatus.text }}</span>
            </div>
          </div>
        </div>

        <!-- 文件预览与分析结果卡片 -->
        <div class="ai-left-panel">
          <div class="preview-card">
            <div class="preview-card-header">
              <div class="preview-tabs">
                <button class="preview-tab" :class="{ active: previewTab === 'file' }" @click="previewTab = 'file'">
                  文件预览
                </button>
                <button v-if="hasAnalysisContent" class="preview-tab" :class="{ active: previewTab === 'analysis' }"
                  @click="previewTab = 'analysis'">
                  分析结果
                </button>
              </div>
            <div class="modification-result-bar" v-if="modifiedExcelInfo">
              <div class="modification-info">
                <span class="modification-icon">🛠️</span>
                <div class="modification-text">
                  <div class="modification-title">已生成修改后的文件</div>
                  <div class="modification-meta">{{ modifiedExcelInfo.fileName }}</div>
                </div>
              </div>
              <div class="modification-actions">
                <div class="modification-email-group">
                  <input
                    type="email"
                    class="modification-email-input"
                    v-model="emailForm.email"
                    :disabled="emailForm.sending"
                    placeholder="请输入邮箱地址，获取修改后的文件"
                  />
                  <button
                    class="modification-email-btn"
                    :disabled="emailForm.sending"
                    @click="sendModifiedExcelEmail"
                  >
                    {{ emailForm.sending ? '发送中...' : '发送到邮箱' }}
                  </button>
                </div>
              </div>
              <p
                class="modification-email-status"
                v-if="emailForm.statusMessage"
                :class="['status-' + emailForm.statusType]"
              >
                {{ emailForm.statusMessage }}
              </p>
            </div>
            </div>
            <div class="preview-card-body">
              <div v-show="previewTab === 'file'" class="preview-pane">
                <div class="inline-preview-shell">
                  <div class="inline-preview-header">
                    <div class="header-content">
                      <div class="inline-preview-title">{{ selectedFileName || '请选择文件' }}</div>
                      <div class="inline-preview-meta" v-if="previewData">
                        工作表: {{ getCurrentSheetName() }} · 每页 {{ previewState.pageSize }} 行
                      </div>
                      <div class="inline-preview-meta" v-else>
                        支持xlsx、xls、csv等格式
                      </div>
                    </div>
                    <button class="fullscreen-btn" v-if="selectedFileId" @click="toggleFullscreen">全屏查看</button>
                  </div>
                  <div class="inline-preview-body" ref="previewBodyRef">
                    <div v-if="!selectedFileId" class="empty-preview">
                      请选择左上角的文件，系统会自动加载预览内容
                    </div>
                    <div v-else-if="previewLoading" class="empty-preview">
                      正在加载Excel数据...
                    </div>
                    <div v-else-if="previewError" class="empty-preview" style="color: #ff4d4f;">
                      ⚠️ {{ previewError }}
                    </div>
                    <div v-else-if="previewData" class="preview-table-wrapper">
                      <table class="preview-table">
                        <thead>
                          <tr>
                            <th v-for="header in previewData.headers"
                              :key="header.dbFieldName || header.originalHeader">
                              {{ header.originalHeader || header.dbFieldName }}
                            </th>
                          </tr>
                        </thead>
                        <tbody>
                          <tr v-for="(row, index) in previewData.dataRows" :key="index">
                            <td v-for="header in previewData.headers"
                              :key="header.dbFieldName || header.originalHeader">
                              {{ formatCellValue(row[header.dbFieldName]) }}
                            </td>
                          </tr>
                        </tbody>
                      </table>
                    </div>
                  </div>
                  <div class="inline-preview-footer" v-if="selectedFileId && previewData">
                    <div class="inline-pagination">
                      <button class="inline-nav-btn" :disabled="previewState.currentPage <= 1"
                        @click="changePreviewPage(-1)">
                        上一页
                      </button>
                      <span class="inline-pagination-info">
                        第 {{ getPreviewStartRecord() }}-{{ getPreviewEndRecord() }} 行，共 {{ previewState.totalRecords }}
                        行
                      </span>
                      <button class="inline-nav-btn" :disabled="previewState.currentPage >= previewState.totalPages"
                        @click="changePreviewPage(1)">
                        下一页
                      </button>
                    </div>
                    <div class="inline-sheet-select" v-if="previewState.sheets && previewState.sheets.length > 1">
                      <label for="inlineSheetSelect">工作表</label>
                      <el-select id="inlineSheetSelect" v-model="previewState.currentSheetIndex"
                        @change="handleSheetChange">
                        <el-option v-for="(sheet, index) in previewState.sheets" :key="index"
                          :label="sheet.sheetName || `Sheet${index + 1}`" :value="index">
                        </el-option>
                      </el-select>
                    </div>
                  </div>
                </div>
              </div>
              <div v-show="previewTab === 'analysis'" class="preview-pane">
                <div class="analysis-result-container">
                  <div v-if="
                    !typeResult &&
                    (!latestChartResult ||
                      !latestChartResult.needChart ||
                      !latestChartResult.chartDataList ||
                      latestChartResult.chartDataList.length === 0)
                  " class="empty-analysis">
                    尚未生成分析结果
                  </div>
                  <div v-else>
                    <div v-if="typeResult" class="analysis-result-card">
                      <div class="analysis-result-header">
                        <h5>{{ latestChartResult?.chartTitle || '分析结论' }}</h5>
                        <div class="analysis-meta" v-if="selectedFileName">
                          当前文件：{{ selectedFileName }}
                        </div>
                      </div>
                      <div class="analysis-text">
                        {{ typeResult }}
                      </div>
                    </div>
                    <div v-if="
                      latestChartResult &&
                      latestChartResult.needChart &&
                      latestChartResult.chartDataList &&
                      latestChartResult.chartDataList.length
                    " class="analysis-chart-card">
                      <div class="chart-title">
                        {{ latestChartResult.chartTitle || '生成的图表' }}
                      </div>
                      <div class="chart-container">
                        <canvas ref="analysisChartCanvasRef"></canvas>
                      </div>
                      <button class="download-chart-btn" @click="downloadChartImage">
                        下载统计图
                      </button>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
      <!-- 中间拖拽手柄：调节左右面板宽度 -->
      <div class="panel-resize-handle" v-panel-resize="{ minLeftWidth: 550, minRightWidth: 450, maxRightWidth: 670 }">
      </div>
      <!-- 右侧聊天与进度区域 -->
      <div class="ai-right-panel">
        <div class="ai-chat-card">
          <div class="ai-chat-header">
            <h4 class="chat-header-title">文件上传</h4>
            <button class="reset-btn" @click="resetPanel">重置</button>
          </div>
          <div class="chat-messages-wrapper">
            <div class="chat-messages" ref="chatMessagesRef">
              <div v-if="!hasChatMessages" class="message ai empty-state">
                <p>请先选择一个文件并输入您的需求，例如：</p>
                <ul>
                  <li>请将月度销售额绘制成折线图</li>
                  <li>分析收入和成本的同比情况</li>
                  <li>找出异常数据并生成图表</li>
                </ul>
              </div>
            </div>
          </div>
          <div class="chat-input expanded">
            <textarea v-model="chatInput" rows="3" placeholder="请输入对于上传文件的任何分析处理需求..."
              @keyup.enter.ctrl="sendMessage"></textarea>
            <button class="submit-btn" @click="sendMessage" :disabled="!selectedFileId || sending || !chatInput.trim()">
              <img src="@/assets/image/send.svg" alt="发送" class="send-icon" />
              <span>发送</span>
            </button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, nextTick, watch, computed } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { getFileList, previewExcel, restoreFile } from '@/api/file';
import {
  getLlmProviders,
  testLlmProvider,
  switchLlmProvider,
  aiChatStream,
  getCurrentLlmProvider,
  sendEmail,
} from '@/api/ai';
import showMessage from '@/utils/message';
import panelResizeDirective from '@/hooks/usePanelResize';
import { processSseStream } from '@/utils/sse';
import { Chart, registerables } from 'chart.js';
import ChartDataLabels from 'chartjs-plugin-datalabels';

Chart.register(...registerables, ChartDataLabels);

// ----------------------- 基础路由与共享状态 -----------------------

const route = useRoute();
const router = useRouter();

// ===== 大模型管理：选择、检测与状态提示 =====
const llmProviders = ref([]);
const selectedLlm = ref('');
const currentLlmProvider = ref('');
const llmStatus = reactive({
  indicator: 'offline', // 'online' | 'offline' | 'testing'
  text: '当前模型: 未选择',
});
const fileList = ref([]);
const selectedFileId = ref('');
const selectedFileName = ref('');
const previewTab = ref('file');
const typeResult = ref(null);
// 保存完整的图表结果数据，用于在左侧生成动态图表
const latestChartResult = ref(null);
const analysisChartCanvasRef = ref(null);
let analysisChartInstance = null;
const chatInput = ref('');
const sending = ref(false);
const chatMessagesRef = ref(null);
const hasChatMessages = ref(false); // 跟踪是否有聊天记录
const previewBodyRef = ref(null);
const previewLoading = ref(false);
const previewError = ref('');
const previewData = ref(null);
const vPanelResize = panelResizeDirective;
const modifiedExcelInfo = ref(null);
const emailForm = reactive({
  email: '',
  sending: false,
  statusMessage: '',
  statusType: '',
});
const restoreLoading = ref(false);

// 预览状态
const previewState = reactive({
  currentPage: 1,
  pageSize: 20,
  totalPages: 1,
  totalRecords: 0,
  currentSheetIndex: 0,
  sheets: [],
});

const resetEmailForm = () => {
  emailForm.email = '';
  emailForm.sending = false;
  emailForm.statusMessage = '';
  emailForm.statusType = '';
};

const resetModificationState = () => {
  modifiedExcelInfo.value = null;
  resetEmailForm();
};

const extractOssKeyFromUrl = (url) => {
  if (!url) return '';
  try {
    const parsed = new URL(url);
    return parsed.pathname.replace(/^\/+/, '');
  } catch (error) {
    const parts = url.split('//');
    if (parts.length > 1) {
      const pathIndex = parts[1].indexOf('/');
      if (pathIndex >= 0) {
        return parts[1].substring(pathIndex + 1);
      }
    }
    return url.startsWith('/') ? url.slice(1) : url;
  }
};

const buildModifiedExcelInfo = (url) => {
  if (!url) return null;
  const fileName = decodeURIComponent(url.split('/').pop() || '修改后的文件.xlsx');
  const ossKey = extractOssKeyFromUrl(url);
  return {
    url,
    fileName,
    ossKey,
  };
};

const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

// 计算属性：处理文件列表，截断过长的文件名
const displayFileList = computed(() => {
  return fileList.value.map(file => ({
    ...file,
    displayName: file.fileName && file.fileName.length > 30
      ? file.fileName.substring(0, 15) + '...'
      : file.fileName
  }));
});

// 计算属性：是否有分析内容
const hasAnalysisContent = computed(() => {
  const chart = latestChartResult.value;
  const hasChart =
    chart &&
    chart.needChart &&
    chart.chartDataList &&
    chart.chartDataList.length > 0;

  return Boolean(typeResult.value || hasChart);
});

/**
 * 加载大模型列表，并在成功后同步当前模型状态。
 */
const loadLlmProviders = async () => {
  try {
    const res = await getLlmProviders();
    if (res.code === 200) {
      llmProviders.value = res.data || [];
      // 列表加载完成后再获取当前使用的大模型
      await loadCurrentLlmProvider();
    }
  } catch (error) {
    showMessage(error.message || '加载大模型列表失败', 'error');
  }
};

/**
 * 查询当前正在使用的大模型，更新状态展示。
 */
const loadCurrentLlmProvider = async () => {
  try {
    const res = await getCurrentLlmProvider();
    if (res.code === 200 && res.data?.currentProvider) {
      currentLlmProvider.value = res.data.currentProvider;
      // 如果当前提供商在下拉列表中，自动选中
      const exists = llmProviders.value.some(p => p.name === currentLlmProvider.value);
      if (exists) {
        selectedLlm.value = currentLlmProvider.value;
      }
      llmStatus.indicator = 'online';
      llmStatus.text = `当前模型: ${currentLlmProvider.value}`;
    } else {
      llmStatus.indicator = 'offline';
      llmStatus.text = '当前模型: 未选择';
    }
  } catch (error) {
    // 后台获取失败时不打断主流程，仅标记为离线
    llmStatus.indicator = 'offline';
    llmStatus.text = '当前模型: 未选择';
  }
};

/**
 * 主动测试当前选择的大模型连通性。
 */
const testLlm = async () => {
  if (!selectedLlm.value) return;
  try {
    llmStatus.indicator = 'testing';
    llmStatus.text = `正在测试模型 ${selectedLlm.value}...`;
    await testLlmProvider(selectedLlm.value);
    showMessage('连接测试成功', 'success');
    llmStatus.indicator = 'online';
    llmStatus.text = `当前模型: ${selectedLlm.value}（连接正常）`;
  } catch (error) {
    showMessage(error.message || '连接测试失败', 'error');
    llmStatus.indicator = 'offline';
    llmStatus.text = `当前模型: ${selectedLlm.value}（连接失败）`;
  }
};

/**
 * 切换所选大模型并更新状态提示。
 */
const handleLlmChange = async () => {
  if (!selectedLlm.value) return;
  try {
    await switchLlmProvider(selectedLlm.value);
    showMessage('切换成功', 'success');
    currentLlmProvider.value = selectedLlm.value;
    llmStatus.indicator = 'online';
    llmStatus.text = `当前模型: ${currentLlmProvider.value}`;
  } catch (error) {
    showMessage(error.message || '切换失败', 'error');
  }
};

/**
 * 拉取用户可选的文件清单，供下拉框展示。
 */
const loadFiles = async () => {
  try {
    const res = await getFileList({ pageNum: 1, pageSize: 1000 });
    if (res.code === 200) {
      fileList.value = res.data.records || [];
    }
  } catch (error) {
    showMessage(error.message || '加载文件列表失败', 'error');
  }
};

/**
 * 同步刷新大模型与文件列表，保持界面最新。
 */
const refreshLists = async () => {
  try {
    await Promise.all([loadLlmProviders(), loadFiles()]);
    showMessage('刷新成功', 'success');
  } catch (error) {
    showMessage(error.message || '刷新失败', 'error');
  }
};

/**
 * 将修改后的Excel发送到邮箱
 */
const sendModifiedExcelEmail = async () => {
  if (!modifiedExcelInfo.value) {
    showMessage('暂无可发送的修改文件', 'warning');
    return;
  }
  if (emailForm.sending) {
    return;
  }

  const email = emailForm.email.trim();
  if (!email) {
    emailForm.statusMessage = '请输入邮箱地址';
    emailForm.statusType = 'error';
    return;
  }
  if (!EMAIL_REGEX.test(email)) {
    emailForm.statusMessage = '请输入有效的邮箱地址';
    emailForm.statusType = 'error';
    return;
  }

  try {
    emailForm.sending = true;
    emailForm.statusMessage = '正在发送邮件...';
    emailForm.statusType = 'info';
    await sendEmail({
      email,
      excelUrl: modifiedExcelInfo.value.url,
      fileName: modifiedExcelInfo.value.fileName,
    });
    emailForm.statusMessage = '邮件发送成功，请查收';
    emailForm.statusType = 'success';
    showMessage('邮件发送成功', 'success');
  } catch (error) {
    const message = error?.response?.data?.message || error.message || '邮件发送失败，请稍后重试';
    emailForm.statusMessage = message;
    emailForm.statusType = 'error';
    showMessage(message, 'error');
  } finally {
    emailForm.sending = false;
  }
};

/**
 * 调用后端执行数据复原
 */
const handleRestoreFile = async () => {
  if (!selectedFileId.value) {
    showMessage('请先选择文件', 'warning');
    return;
  }

  if (restoreLoading.value) return;

  try {
    restoreLoading.value = true;
    await restoreFile(selectedFileId.value);
    showMessage('一键复原成功', 'success');
    loadPreview();
  } catch (error) {
    const message = error?.response?.data?.message || error.message || '一键复原失败';
    showMessage(message, 'error');
  } finally {
    restoreLoading.value = false;
  }
};

/**
 * 监听文件选择变化，更新名称并自动加载预览。
 */
const handleFileChange = () => {
  console.log('handleFileChange被调用，selectedFileId:', selectedFileId.value);

  if (!selectedFileId.value) {
    // 清除预览数据
    selectedFileName.value = '';
    previewData.value = null;
    previewError.value = '';
    resetPreviewState();
    resetModificationState();
    return;
  }

  // 查找文件信息
  const file = fileList.value.find(f => {
    // 处理可能的类型不匹配（字符串vs数字）
    return String(f.fileId) === String(selectedFileId.value) || f.fileId === selectedFileId.value;
  });

  if (file) {
    selectedFileName.value = file.fileName;
    console.log('找到文件:', file.fileName);
  } else {
    console.warn('未找到文件，selectedFileId:', selectedFileId.value, 'fileList:', fileList.value);
    selectedFileName.value = '';
  }

  // 选择文件后自动加载预览
  if (selectedFileId.value) {
    console.log('开始加载预览，fileId:', selectedFileId.value);
    loadPreview();
  }
};

/**
 * 将分页、sheet 等预览状态重置为初始值。
 */
const resetPreviewState = () => {
  previewState.currentPage = 1;
  previewState.pageSize = 20;
  previewState.totalPages = 1;
  previewState.totalRecords = 0;
  previewState.currentSheetIndex = 0;
  previewState.sheets = [];
};

/**
 * 根据当前 fileId + 分页信息拉取文件预览数据。
 */
const loadPreview = async () => {
  if (!selectedFileId.value) {
    console.warn('loadPreview: selectedFileId为空');
    return;
  }

  console.log('loadPreview开始，fileId:', selectedFileId.value, 'page:', previewState.currentPage);
  previewLoading.value = true;
  previewError.value = '';
  previewData.value = null; // 清空之前的数据

  try {
    const res = await previewExcel(selectedFileId.value, {
      page: previewState.currentPage,
      pageSize: previewState.pageSize,
      sheetIndex: previewState.currentSheetIndex,
    });

    console.log('预览API响应:', res);

    if (res.code === 200) {
      const data = res.data || {};
      console.log('预览数据:', data);

      previewData.value = {
        headers: data.headers || [],
        dataRows: data.dataRows || [],
      };

      // 更新预览状态
      if (data.sheets && data.sheets.length > 0) {
        previewState.sheets = data.sheets;
        previewState.currentSheetIndex = data.currentSheetIndex || 0;
      }
      previewState.totalPages = data.paginationInfo?.totalPages || 1;
      previewState.totalRecords = data.paginationInfo?.totalRecords || 0;

      console.log('预览加载成功，数据行数:', previewData.value.dataRows.length);
    } else {
      previewError.value = res.message || '加载预览失败';
      console.error('预览加载失败:', previewError.value);
    }
  } catch (error) {
    previewError.value = error.message || '加载预览失败，请重试';
    console.error('预览加载异常:', error);
  } finally {
    previewLoading.value = false;
  }
};

/**
 * 修改完成后重新拉取预览，确保左侧实时展示最新内容
 */
const refreshPreviewAfterModification = () => {
  if (!selectedFileId.value) {
    return;
  }
  loadPreview();
};

/**
 * 切换表格预览分页，delta 正负决定方向。
 */
const changePreviewPage = (delta) => {
  const newPage = previewState.currentPage + delta;
  if (newPage >= 1 && newPage <= previewState.totalPages) {
    previewState.currentPage = newPage;
    loadPreview();
  }
};

/**
 * 切换不同工作表时重置分页并重新加载。
 */
const handleSheetChange = () => {
  previewState.currentPage = 1;
  loadPreview();
};

/**
 * 将 API 返回的单元格值格式化为可读文本。
 */
const formatCellValue = (value) => {
  if (value === null || value === undefined) return '-';
  if (typeof value === 'number') {
    if (Number.isInteger(value)) {
      return value.toLocaleString();
    }
    return value.toFixed(2);
  }
  return String(value);
};

/** 计算当前页第一条记录的行号（用户展示用） */
const getPreviewStartRecord = () => {
  if (previewState.totalRecords === 0) return 0;
  return (previewState.currentPage - 1) * previewState.pageSize + 1;
};

/** 计算当前页最后一条记录的行号（用户展示用） */
const getPreviewEndRecord = () => {
  const end = previewState.currentPage * previewState.pageSize;
  return Math.min(end, previewState.totalRecords);
};

/** 返回当前 sheet 的名称，若不存在则回退到默认值 */
const getCurrentSheetName = () => {
  if (previewState.sheets && previewState.sheets.length > 0) {
    const currentSheet = previewState.sheets[previewState.currentSheetIndex];
    return currentSheet?.sheetName || `Sheet${previewState.currentSheetIndex + 1}`;
  }
  return 'Sheet1';
};


/**
 * 将当前 Chart.js 图表导出为 PNG 并下载。
 */
const downloadChartImage = () => {
  const canvas = analysisChartCanvasRef.value;
  if (!canvas || !analysisChartInstance) {
    showMessage('暂无可下载的图表', 'warning');
    return;
  }

  const safeTitle = '图表';
  const link = document.createElement('a');
  link.href = canvas.toDataURL('image/png', 1.0);
  link.download = `${safeTitle}.png`;
  link.click();
  showMessage('统计图已保存为图片', 'success');
};


/**
 * 在新标签页打开全屏预览页面，传递当前文件信息。
 */
const toggleFullscreen = () => {
  if (!selectedFileId.value) {
    showMessage('请先选择文件', 'warning');
    return;
  }

  const url = router.resolve({
    name: 'FullscreenPreview',
    query: {
      fileId: selectedFileId.value,
      fileName: selectedFileName.value,
    },
  }).href;

  // 在新标签页打开
  window.open(url, '_blank');
};

/**
 * 将面板中的所有状态还原初始，包括聊天与 URL。
 */
const clearChatMessages = () => {
  if (!chatMessagesRef.value) return;
  const messages = chatMessagesRef.value.querySelectorAll('.message:not(.empty-state)');
  messages.forEach(msg => msg.remove());
};

const resetPanel = () => {
  // 先清除所有状态，再清除URL参数，避免状态被重新加载

  // 清除所有文件相关状态（包括selectedFileName，这样preview-pills会消失）
  selectedFileId.value = '';
  selectedFileName.value = '';
  resetModificationState();

  // 清除分析结果相关状态（这样分析结果的pill也会消失）
  typeResult.value = null;
  latestChartResult.value = null;
  if (analysisChartInstance) {
    analysisChartInstance.destroy();
    analysisChartInstance = null;
  }

  // 清除预览数据
  previewData.value = null;
  previewError.value = '';
  resetPreviewState();

  // 重置预览tab
  previewTab.value = 'file';

  // 清空聊天记录标记和消息（这样会显示原始提示词）
  hasChatMessages.value = false;

  // 只移除动态添加的消息，保留Vue模板中的提示词元素
  clearChatMessages();

  // 清除URL参数，避免页面刷新时重新加载
  // 使用nextTick确保状态更新完成后再清除URL
  nextTick(() => {
    if (route.query.fileId || route.query.chartData || route.query.showPreview ||
      route.query.userInput || route.query.aiResponse || route.query.showAnalysis) {
      router.replace({
        path: route.path,
        query: {}
      });
    }
  });

  showMessage('已重置AI助手界面', 'success', 1500);
};

/**
 * 发送聊天请求：逐步渲染流式进度、SQL、表格以及最终分析。
 * 同时保持聊天区和左侧分析 tab 状态同步。
 */
const sendMessage = async () => {
  if (!selectedFileId.value || !chatInput.value.trim() || sending.value) return;

  resetModificationState();
  sending.value = true;
  const userInput = chatInput.value.trim();
  chatInput.value = '';

  // 添加用户消息
  hasChatMessages.value = true; // 标记有聊天记录
  const userMsg = document.createElement('div');
  userMsg.className = 'message user';
  userMsg.textContent = userInput;
  chatMessagesRef.value.appendChild(userMsg);

  // 创建进度消息容器
  const progressMsg = document.createElement('div');
  progressMsg.className = 'message ai progress-message';

  const stagesEl = document.createElement('div');
  stagesEl.className = 'progress-stages';
  progressMsg.appendChild(stagesEl);

  chatMessagesRef.value.appendChild(progressMsg);
  await nextTick();
  chatMessagesRef.value.scrollTop = chatMessagesRef.value.scrollHeight;

  // 工具函数：新增阶段行（带蓝色圆点的列表项）
  const pushStage = (stageKey, message, detail) => {
    if (!message && !detail) return;
    const stageItem = document.createElement('div');
    stageItem.className = 'progress-stage-item';

    const stageText = document.createElement('span');
    stageText.className = 'stage-text';
    stageText.textContent = message || stageKey || '';

    stageItem.appendChild(stageText);

    stagesEl.appendChild(stageItem);

    // 自动滚动到最新进度
    stagesEl.scrollTop = stagesEl.scrollHeight;

    // 确保整个聊天窗口也跟随滚动（使用平滑滚动可能更好，但这里为了即时性直接设置）
    if (chatMessagesRef.value) {
      // 使用 requestAnimationFrame 确保在渲染后执行
      requestAnimationFrame(() => {
        chatMessagesRef.value.scrollTop = chatMessagesRef.value.scrollHeight;
      });
    }
  };

  try {
    const response = await aiChatStream(selectedFileId.value, userInput);
    const reader = response.body?.getReader?.();
    if (!reader) {
      throw new Error('无法读取服务器推送的数据流');
    }

    // 处理单个 SSE 事件
    const handleEvent = (eventType, rawData) => {
      let json;
      try {
        json = typeof rawData === 'string' ? JSON.parse(rawData) : rawData;
      } catch {
        return;
      }

      // 兼容两种格式：直接字段 / 嵌套在 result 中
      const payload = json.result || json;
      
      // 保存用户输入用于后续判断（在闭包中访问）
      const currentUserInput = userInput;

      // 错误事件
      if (eventType === 'error') {
        pushStage('ERROR', '请求失败', payload.error || payload.message || '处理出错');
        showMessage(payload.error || payload.message || '发送失败', 'error');
        return;
      }

      // 普通进度 / 开始 / 消息事件：直接展示文本
      if (payload.message) {
        pushStage(payload.stage, payload.message, payload.detail || '');
      }

      // SQL 信息
      if (payload.sqlQuery) {
        const sqlContainer = document.createElement('div');
        sqlContainer.className = 'stage-sql-container';

        const sqlLabel = document.createElement('div');
        sqlLabel.className = 'stage-sql-label';
        sqlLabel.textContent = '生成的 SQL：';
        sqlContainer.appendChild(sqlLabel);

        const sqlCode = document.createElement('pre');
        sqlCode.className = 'stage-sql-code';
        sqlCode.textContent = payload.sqlQuery;
        sqlContainer.appendChild(sqlCode);

        // 将 SQL 容器添加到最后一个 progress-stage-item 中，而不是 stagesEl
        const lastStageItem = stagesEl.querySelector('.progress-stage-item:last-child');
        if (lastStageItem) {
          lastStageItem.appendChild(sqlContainer);
        } else {
          // 如果没有找到，则添加到 stagesEl（向后兼容）
          stagesEl.appendChild(sqlContainer);
        }
      }

      // 结果预览（如果有结构化数据）- 支持 resultData 和 resultPreview
      const resultData = payload.resultData || payload.resultPreview;
      if (Array.isArray(resultData) && resultData.length > 0) {
        const resultContainer = document.createElement('div');
        resultContainer.className = 'stage-result-container';

        const resultLabel = document.createElement('div');
        resultLabel.className = 'stage-result-label';
        resultLabel.textContent = `查询结果预览（共 ${payload.resultCount ?? resultData.length} 条）`;
        resultContainer.appendChild(resultLabel);

        const tableWrapper = document.createElement('div');
        tableWrapper.className = 'preview-table-wrapper';

        const table = document.createElement('table');
        table.className = 'preview-table';

        const thead = document.createElement('thead');
        const headerRow = document.createElement('tr');

        const firstRow = resultData[0];
        const columns = firstRow && typeof firstRow === 'object'
          ? Object.keys(firstRow)
          : [];

        columns.forEach(col => {
          const th = document.createElement('th');
          th.textContent = col;
          headerRow.appendChild(th);
        });
        thead.appendChild(headerRow);
        table.appendChild(thead);

        const tbody = document.createElement('tbody');
        resultData.slice(0, 20).forEach(row => {
          const tr = document.createElement('tr');
          columns.forEach(col => {
            const td = document.createElement('td');
            td.textContent = row[col];
            tr.appendChild(td);
          });
          tbody.appendChild(tr);
        });
        table.appendChild(tbody);

        tableWrapper.appendChild(table);
        resultContainer.appendChild(tableWrapper);

        // 将结果容器添加到最后一个 progress-stage-item 中
        const lastStageItem = stagesEl.querySelector('.progress-stage-item:last-child');
        if (lastStageItem) {
          lastStageItem.appendChild(resultContainer);
        } else {
          // 如果没有找到，则添加到 stagesEl（向后兼容）
          stagesEl.appendChild(resultContainer);
        }
      }

      // 最终完成事件（complete 或带 aiResponse），同时尝试收集图表信息
      const finalResponse = payload.aiResponse || payload.aiResponseContent || payload.finalText || payload.summary;
      if (eventType === 'complete' || finalResponse) {
        if (finalResponse) {
          // 创建AI回复文本，直接显示在进度列表之后
          const aiContent = document.createElement('div');
          aiContent.className = 'ai-response-text';
          aiContent.textContent = finalResponse;
          progressMsg.appendChild(aiContent);

          // 将结果展示到左侧「分析结果」Tab
          typeResult.value = finalResponse;
          previewTab.value = 'analysis';
        }

        // 检查图表数据：优先从 result 字段获取，其次从 payload 直接获取
        const resultObj = json.result || payload.result;
        const chartPayload = resultObj || payload;
        
        // 如果后端返回了图表数据，保存完整结果用于生成动态图表
        if (
          chartPayload &&
          chartPayload.needChart &&
          Array.isArray(chartPayload.chartDataList) &&
          chartPayload.chartDataList.length > 0
        ) {
          // 构建图表响应对象
          const chartResponse = {
            needChart: true,
            chartType: chartPayload.chartType || 'bar',
            chartDataList: chartPayload.chartDataList,
            xlabel: chartPayload.xlabel || '类别',
            ylabel: chartPayload.ylabel || '数值',
            chartTitle: chartPayload.chartTitle || chartPayload.chartDescription || '生成的图表',
            chartDescription: chartPayload.chartDescription || finalResponse || '图表生成成功',
          };
          latestChartResult.value = chartResponse;
          
          // 如果没有AI回复文本，使用图表描述
          if (!finalResponse && chartResponse.chartDescription) {
            typeResult.value = chartResponse.chartDescription;
            previewTab.value = 'analysis';
          }
        } else if (
          // 如果没有明确的图表数据，但用户请求了图表且有resultPreview数据，尝试自动生成图表
          eventType === 'complete' &&
          resultData &&
          Array.isArray(resultData) &&
          resultData.length > 0
        ) {
          // 检查用户输入是否包含图表相关关键词（简单判断）
          // 这里可以根据实际需求调整判断逻辑
          const userInputLower = (currentUserInput || '').toLowerCase();
          const chartKeywords = ['图表', '图', 'chart', '可视化', '趋势', '对比', '分析'];
          const mightNeedChart = chartKeywords.some(keyword => userInputLower.includes(keyword));
          
          if (mightNeedChart) {
            // 自动生成图表数据
            const chartResponse = {
              needChart: true,
              chartType: 'bar', // 默认柱状图
              chartDataList: resultData,
              xlabel: '类别',
              ylabel: '数值',
              chartTitle: '数据图表',
              chartDescription: '根据查询结果自动生成的图表',
            };
            latestChartResult.value = chartResponse;
            previewTab.value = 'analysis';
          }
        }

        if (payload?.isModificationRequest && payload?.modifiedExcelUrl) {
          const info = buildModifiedExcelInfo(payload.modifiedExcelUrl);
          if (info) {
            modifiedExcelInfo.value = info;
            resetEmailForm();
            refreshPreviewAfterModification();
          }
        }
      }
    };

    await processSseStream(reader, handleEvent);
    if (chatMessagesRef.value) {
      chatMessagesRef.value.scrollTop = chatMessagesRef.value.scrollHeight;
    }
  } catch (error) {
    pushStage('请求失败', error.message || '发送失败，请稍后重试');
    showMessage(error.message || '发送失败', 'error');
  } finally {
    sending.value = false;
  }
};

// 监听最终图表结果，渲染左侧分析图表
watch(
  latestChartResult,
  async (val) => {
    if (
      !val ||
      !val.needChart ||
      !Array.isArray(val.chartDataList) ||
      val.chartDataList.length === 0
    ) {
      if (analysisChartInstance) {
        analysisChartInstance.destroy();
        analysisChartInstance = null;
      }
      return;
    }

    await nextTick();
    if (!analysisChartCanvasRef.value) return;
    try {
      await renderAnalysisChart(val, analysisChartCanvasRef.value);
    } catch (error) {
      console.error('渲染分析图表失败:', error);
      showMessage(error.message || '渲染图表失败', 'error');
    }
  },
  { flush: 'post' }
);

/**
 * 根据最新的 AI 结果在左侧卡片中绘制 Chart.js 图表。
 */
async function renderAnalysisChart(result, canvasEl) {
  if (!canvasEl) return;
  const ctx = canvasEl.getContext('2d');
  if (!ctx) return;

  // 如果已有旧图表实例，先销毁
  if (analysisChartInstance) {
    try {
      analysisChartInstance.destroy();
    } catch (e) {
      console.warn('销毁旧图表实例失败:', e);
    }
    analysisChartInstance = null;
  }

  const chartData = result.chartDataList || [];
  // 规范化图表类型，尽量兼容后端返回的各种写法
  const rawType = (result.chartType || 'bar').toString().toLowerCase();
  let chartType = 'bar';
  if (rawType.includes('line')) {
    chartType = 'line';
  } else if (rawType.includes('pie')) {
    chartType = 'pie';
  } else if (rawType.includes('doughnut') || rawType.includes('ring')) {
    chartType = 'doughnut';
  } else if (rawType.includes('bar') || rawType.includes('column')) {
    chartType = 'bar';
  }
  const xlabel = result.xlabel || '类别';
  const ylabel = result.ylabel || '数值';

  const parsed = parseChartData(chartData, chartType, xlabel, ylabel);
  if (!parsed || !parsed.labels || !parsed.labels.length || !parsed.datasets || !parsed.datasets.length) {
    console.warn('图表数据为空或解析失败:', parsed);
    return;
  }

  const { labels, datasets } = parsed;

  const isPieLike = chartType === 'pie' || chartType === 'doughnut';

  const chartOptions = {
    responsive: true,
    maintainAspectRatio: !isPieLike,
    aspectRatio: isPieLike ? 1 : undefined,
    layout: isPieLike
      ? {
        padding: {
          top: 16,
          bottom: 16,
          left: 16,
          right: 16,
        },
      }
      : undefined,
    plugins: {
      legend: {
        display: isPieLike ? true : datasets.length > 1,
        position: 'top',
      },
      title: {
        display: false,
        text: result.chartTitle || '',
      },
      datalabels: {
        anchor: chartType === 'bar' ? 'end' : 'center',
        align: chartType === 'bar' ? 'end' : 'center',
        color: '#000',
        font: {
          size: 11,
          weight: 'bold',
        },
        formatter(value, context) {
          if (isPieLike) {
            const dataset = context.dataset;
            const total = dataset.data.reduce((a, b) => a + b, 0) || 1;
            const percentage = ((value / total) * 100).toFixed(1);
            const label =
              (context.chart.data.labels && context.chart.data.labels[context.dataIndex]) || '';
            return `${label}\n${percentage}%`;
          }
          if (typeof value === 'number') {
            return value.toLocaleString('zh-CN');
          }
          return String(value);
        },
      },
    },
    scales: isPieLike
      ? {}
      : {
          x: {
            title: {
              display: !!xlabel,
              text: xlabel,
            },
          },
          y: {
            title: {
              display: !!ylabel,
              text: ylabel,
            },
            beginAtZero: true,
          },
        },
  };

  if (isPieLike) {
    chartOptions.radius = '70%';
    if (chartType === 'doughnut') {
      chartOptions.cutout = '55%';
    }
  }

  analysisChartInstance = new Chart(ctx, {
    type: chartType,
    data: {
      labels,
      datasets,
    },
    options: chartOptions,
  });
}

// —— 以下为图表数据解析函数，直接复用原始逻辑，尽量保持行为一致 ——

/**
 * 解析后端返回的 chartDataList，兼容多种格式（多年份/多地区等）。
 * 返回 Chart.js 可直接使用的 labels + datasets 结构。
 */
function parseChartData(chartData, chartType, xlabel, ylabel) {
  if (!chartData || chartData.length === 0) {
    return { labels: [], datasets: [] };
  }

  // 标准化数据：确保所有行都有相同的结构
  const normalizedData = chartData.map(row => {
    const normalized = {};
    for (const key in row) {
      normalized[key] = row[key];
    }
    return normalized;
  });

  const firstRow = normalizedData[0];
  const keys = Object.keys(firstRow);

  // 智能识别分类字段（X轴）
  let categoryKey = findCategoryKey(keys, xlabel);

  // 智能识别数值字段（Y轴）
  let valueKeys = findValueKeys(keys, categoryKey, ylabel);

  // 如果数据是多年份列（例如“地区 + 2014年~2023年”），则按年份为 X 轴，按地区生成多条折线/柱状
  const isMultiYearColumnFormat = valueKeys.length > 1 && valueKeys.every(isYearFieldName);
  if (isMultiYearColumnFormat) {
    const sortedYearKeys = [...valueKeys].sort((a, b) => extractYearFromString(a) - extractYearFromString(b));
    const labels = sortedYearKeys.map(key => key.replace('年', ''));

    const datasets = normalizedData.map((row, index) => {
      const seriesLabel = row[categoryKey] || `系列 ${index + 1}`;
      const data = sortedYearKeys.map(yearKey => {
        const value = row[yearKey];
        if (typeof value === 'number') {
          return Number.isNaN(value) ? 0 : value;
        }
        const cleaned = String(value ?? '').replace(/[,，\s]/g, '');
        const parsed = parseFloat(cleaned);
        return Number.isNaN(parsed) ? 0 : parsed;
      });

      const baseColor = generateColors(1, index)[0];
      return {
        label: seriesLabel,
        data,
        backgroundColor: chartType === 'bar' ? baseColor.replace(/[\d.]+\)$/, '0.7)') : 'transparent',
        borderColor: baseColor,
        borderWidth: chartType === 'line' ? 3 : 2,
        fill: chartType === 'line' ? false : undefined,
        tension: chartType === 'line' ? 0.4 : undefined,
      };
    });

    return { labels, datasets };
  }

  // 根据分类字段对数据进行排序，确保X轴顺序正确（尤其是年份）
  sortNormalizedDataByCategory(normalizedData, categoryKey);

  // 提取标签（X轴）
  const labels = normalizedData.map(row => {
    const value = row[categoryKey];
    if (typeof value === 'string' && (value.includes('年') || /^\d{4}$/.test(value))) {
      return value.replace('年', '');
    }
    return String(value ?? '');
  });

  // 统一处理不同图表类型
  if (chartType === 'pie' || chartType === 'doughnut') {
    const valueKey = valueKeys[0] || keys.find(k => k !== categoryKey);
    if (!valueKey) {
      return { labels: [], datasets: [] };
    }

    const data = normalizedData.map(row => {
      const val = row[valueKey];
      if (typeof val === 'number') {
        return Number.isNaN(val) ? 0 : val;
      }
      const cleaned = String(val).replace(/[,，\s]/g, '');
      const parsed = parseFloat(cleaned);
      return Number.isNaN(parsed) ? 0 : parsed;
    });

    const backgroundColors = generatePieColors(labels.length);

    return {
      labels,
      datasets: [
        {
          label: ylabel || valueKey,
          data,
          backgroundColor: backgroundColors,
        },
      ],
    };
  }

  // 柱状图 / 折线图：支持多个数据集
  const datasets = valueKeys.map((valueKey, index) => {
    const data = normalizedData.map(row => {
      const val = row[valueKey];
      if (typeof val === 'number') {
        return Number.isNaN(val) ? 0 : val;
      }
      const cleaned = String(val).replace(/[,，\s]/g, '');
      const parsed = parseFloat(cleaned);
      return Number.isNaN(parsed) ? 0 : parsed;
    });

    const colors = generateColors(1, index);
    const baseColor = colors[0];

    return {
      label: valueKey === '数值' ? ylabel || valueKey : valueKey,
      data,
      backgroundColor:
        chartType === 'bar' ? baseColor.replace(/[\d.]+\)$/, '0.7)') : 'transparent',
      borderColor: baseColor,
      borderWidth: chartType === 'line' ? 3 : 2,
      fill: chartType === 'line' ? false : undefined,
      tension: chartType === 'line' ? 0.4 : undefined,
    };
  });

  return {
    labels,
    datasets,
  };
}

/** 判断字段名是否类似「2018年」这类年份列 */
function isYearFieldName(fieldName) {
  if (!fieldName) return false;
  return /\d{4}/.test(fieldName);
}

/** 从任意字符串中提取年份数值，失败时返回 -∞ 方便排序 */
function extractYearFromString(value) {
  if (typeof value === 'number') return value;
  const str = String(value ?? '');
  const match = str.match(/\d{4}/);
  return match ? parseInt(match[0], 10) : Number.NEGATIVE_INFINITY;
}

/** 将分类字段转换为可排序的值，优先使用年份或数值 */
function getSortableCategoryValue(rawValue) {
  if (rawValue === null || rawValue === undefined) return Number.NEGATIVE_INFINITY;
  if (typeof rawValue === 'number') {
    return Number.isNaN(rawValue) ? Number.NEGATIVE_INFINITY : rawValue;
  }
  const str = String(rawValue).trim();
  const yearValue = extractYearFromString(str);
  if (yearValue !== Number.NEGATIVE_INFINITY) {
    return yearValue;
  }
  const numeric = parseFloat(str.replace(/[,，\s]/g, ''));
  if (!Number.isNaN(numeric)) {
    return numeric;
  }
  return str;
}

/** 按分类字段排序，确保 X 轴顺序与时间/数值一致 */
function sortNormalizedDataByCategory(data, categoryKey) {
  if (!categoryKey || !Array.isArray(data) || data.length <= 1) return;
  const sortableValues = data.map(row => getSortableCategoryValue(row[categoryKey]));
  const numericSortable = sortableValues.every(
    val => typeof val === 'number' || val === Number.NEGATIVE_INFINITY
  );

  data.sort((a, b) => {
    const valA = getSortableCategoryValue(a[categoryKey]);
    const valB = getSortableCategoryValue(b[categoryKey]);

    if (numericSortable) {
      return valA - valB;
    }
    return String(valA).localeCompare(String(valB), 'zh-CN');
  });
}

/**
 * 根据 xlabel、常见字段名等启发式算法选择分类字段。
 * 同时避免误把年份列当作分类键。
 */
function findCategoryKey(keys, xlabel) {
  const temporalKeywords = ['年份', '年', '时间', '日期', '月份', '月'];
  const hasNonYearKey = keys.some(k => !isYearFieldName(k));

  const matchWithGuard = matcher => {
    const match = matcher();
    if (!match) return null;
    if (hasNonYearKey && isYearFieldName(match)) {
      return null;
    }
    return match;
  };

  if (xlabel) {
    const exactMatch = matchWithGuard(() =>
      keys.find(k => k === xlabel || k.toLowerCase() === xlabel.toLowerCase())
    );
    if (exactMatch) return exactMatch;

    const containsMatch = matchWithGuard(() =>
      keys.find(
        k =>
          k.includes(xlabel) ||
          xlabel.includes(k) ||
          k.toLowerCase().includes(xlabel.toLowerCase())
      )
    );
    if (containsMatch) return containsMatch;
  }

  const commonCategoryNames = [
    '地区',
    '省份',
    '城市',
    '县',
    '区',
    '姓名',
    '名称',
    '类别',
    '分类',
    '类型',
    '项目',
    '产品',
    '商品',
    '服务',
    ...temporalKeywords,
  ];

  for (const name of commonCategoryNames) {
    const match = matchWithGuard(() =>
      keys.find(
        k =>
          k.includes(name) ||
          name.includes(k) ||
          k.toLowerCase().includes(name.toLowerCase())
      )
    );
    if (match) return match;
  }

  const nonNumericKeys = keys.filter(k => {
    if (/\d{4}年/.test(k) && keys.length > 2) return false;
    if (/^\d+/.test(k)) return false;
    return true;
  });

  if (nonNumericKeys.length > 0) {
    return nonNumericKeys[0];
  }

  return keys[0];
}

/** 推断数值字段，优先匹配 ylabel 或常见的数值字段命名 */
function findValueKeys(keys, categoryKey, ylabel) {
  let valueKeys = keys.filter(k => k !== categoryKey);

  if (valueKeys.length === 0) {
    return keys.slice(1);
  }

  const isUnit = ylabel && /[万亿万千百十]元|[万亿万千百十]美元|%|百分比/.test(ylabel);

  if (!isUnit && ylabel) {
    const ylabelMatch = valueKeys.find(
      k =>
        k === ylabel ||
        k.includes(ylabel) ||
        ylabel.includes(k) ||
        k.toLowerCase() === ylabel.toLowerCase()
    );
    if (ylabelMatch && valueKeys.length > 1) {
      return [ylabelMatch];
    }
  }

  if (valueKeys.length === 1) {
    return valueKeys;
  }

  const yearFields = valueKeys.filter(k => /\d+年/.test(k) || /^\d{4}$/.test(k));
  if (yearFields.length > 0) {
    yearFields.sort((a, b) => {
      const yearA = parseInt(a.replace('年', ''), 10) || parseInt(a, 10);
      const yearB = parseInt(b.replace('年', ''), 10) || parseInt(b, 10);
      return yearA - yearB;
    });
    return yearFields;
  }

  const commonValueNames = [
    'GDP',
    '数值',
    '金额',
    '数量',
    '值',
    'value',
    'amount',
    'count',
    'total',
    'sum',
  ];
  for (const name of commonValueNames) {
    const match = valueKeys.find(
      k =>
        k.includes(name) ||
        name.includes(k) ||
        k.toLowerCase().includes(name.toLowerCase())
    );
    if (match) return [match];
  }

  return valueKeys;
}

/** 为图表生成可循环的颜色序列，保持多系列可读性 */
function generatePieColors(count) {
  const baseColors = [
    '#4b8af6',
    '#ff9f43',
    '#ff6b81',
    '#1dd1a1',
    '#5f27cd',
    '#54a0ff',
    '#f368e0',
    '#ee5253',
    '#10ac84',
    '#2e86de',
  ];

  if (count <= baseColors.length) {
    return baseColors.slice(0, count);
  }

  const colors = [];
  for (let i = 0; i < count; i += 1) {
    const hue = Math.round((360 / count) * i);
    colors.push(`hsl(${hue}, 70%, 55%)`);
  }
  return colors;
}

function generateColors(count, offset = 0) {
  const colors = [
    'rgba(54, 162, 235, 1)',
    'rgba(255, 99, 132, 1)',
    'rgba(75, 192, 192, 1)',
    'rgba(255, 206, 86, 1)',
    'rgba(153, 102, 255, 1)',
    'rgba(255, 159, 64, 1)',
    'rgba(199, 199, 199, 1)',
    'rgba(83, 102, 255, 1)',
    'rgba(255, 99, 255, 1)',
    'rgba(99, 255, 132, 1)',
  ];

  const result = [];
  for (let i = 0; i < count; i += 1) {
    result.push(colors[(offset + i) % colors.length]);
  }
  return result;
}

// 监听文件选择变化，自动加载预览
watch(selectedFileId, (newFileId, oldFileId) => {
  console.log('watch selectedFileId变化:', { newFileId, oldFileId });

  if (!newFileId) {
    // 清除预览数据
    selectedFileName.value = '';
    previewData.value = null;
    previewError.value = '';
    resetPreviewState();
    return;
  }

  // 查找文件信息
  const file = fileList.value.find(f => {
    // 部分接口字段为 fileId，这里统一按 fileId 匹配
    return String(f.fileId) === String(newFileId) || f.fileId === newFileId;
  });

  if (file) {
    selectedFileName.value = file.fileName;
    console.log('找到文件，开始加载预览:', file.fileName);
  } else {
    console.warn('未找到文件，fileId:', newFileId, 'fileList长度:', fileList.value.length);
    selectedFileName.value = '';
  }

  // 重置预览状态并加载预览（即使 fileList 还未同步，也能先加载数据）
  resetPreviewState();
  loadPreview();
});

watch(
  fileList,
  (newList) => {
    if (!selectedFileId.value || !Array.isArray(newList)) return;
    const file = newList.find(f => String(f.fileId) === String(selectedFileId.value));
    if (file) {
      selectedFileName.value = file.fileName;
    }
  },
  { deep: false }
);

watch(hasAnalysisContent, hasContent => {
  if (!hasContent && previewTab.value === 'analysis') {
    previewTab.value = 'file';
  }
});

let lastHistoryContextSignature = '';

const applyHistoryContext = ({
  userInput = '',
  aiResponse = '',
  chartData = null,
  showAnalysis = false,
  showPreview = false,
  fileId = '',
}) => {
  // 判断是否是图表数据：通过检查 chartResponse 的特征字段
  const isChartResponse = chartData && (chartData.chartType || chartData.chartData || chartData.chartId);
  const keyParts = [
    fileId || '',
    userInput || '',
    aiResponse || '',
    isChartResponse
      ? `${chartData.chartType || ''}|${chartData.chartTitle || ''}|${(typeof chartData.chartData === 'string' ? JSON.parse(chartData.chartData || '[]') : (chartData.chartData || [])).length}|${chartData.chartDescription || ''}`
      : '',
    showAnalysis ? 'analysis' : '',
    showPreview ? 'preview' : '',
  ];
  const signature = keyParts.join('||');
  if (signature && signature === lastHistoryContextSignature) {
    return;
  }
  lastHistoryContextSignature = signature;

  clearChatMessages();
  hasChatMessages.value = false;

  const appendMessage = (role, content) => {
    if (!content || !chatMessagesRef.value) return;
    const div = document.createElement('div');
    div.className = `message ${role}`;
    div.textContent = content;
    chatMessagesRef.value.appendChild(div);
    hasChatMessages.value = true;
  };

  if (fileId) {
    selectedFileId.value = fileId;
  }

  appendMessage('user', userInput);

  // 使用之前已声明的 isChartResponse 变量
  if (isChartResponse) {
    // 解析 chartData：如果是字符串则解析为数组，否则直接使用
    let chartDataList = [];
    if (chartData.chartData) {
      if (typeof chartData.chartData === 'string') {
        try {
          chartDataList = JSON.parse(chartData.chartData);
        } catch (e) {
          console.warn('解析图表数据失败:', e);
          chartDataList = [];
        }
      } else {
        chartDataList = chartData.chartData;
      }
    }

    const chartResponse = {
      needChart: true,
      chartType: chartData.chartType || 'bar',
      chartDataList: chartDataList,
      xlabel: chartData.xlabel || '类别',
      ylabel: chartData.ylabel || '数值',
      chartTitle: chartData.chartTitle || '生成的图表',
      chartDescription: chartData.chartDescription || '图表生成成功',
    };

    typeResult.value = chartData.chartDescription || '图表生成成功';
    latestChartResult.value = chartResponse;

    appendMessage('ai', chartData.chartDescription || '');

    previewTab.value = showAnalysis ? 'analysis' : 'file';
  } else {
    typeResult.value = null;
    latestChartResult.value = null;
    if (analysisChartInstance) {
      analysisChartInstance.destroy();
      analysisChartInstance = null;
    }

    appendMessage('ai', aiResponse);
    previewTab.value = showPreview ? 'file' : previewTab.value;
  }

  if (chatMessagesRef.value) {
    chatMessagesRef.value.scrollTop = chatMessagesRef.value.scrollHeight;
  }
};

// 初始化：加载模型/文件列表，并处理从其它页面带来的上下文
onMounted(() => {
  loadLlmProviders();
  loadFiles();

  // 如果路由中有fileId参数，自动选择
  if (route.query.fileId) {
    selectedFileId.value = route.query.fileId;
  }

  // 监听从历史记录跳转过来的图表数据
  if (route.query.chartData) {
    try {
      const chartData = JSON.parse(decodeURIComponent(route.query.chartData));
      applyHistoryContext({
        chartData,
        userInput: route.query.userInput ? decodeURIComponent(route.query.userInput) : '',
        showAnalysis: route.query.showAnalysis === 'true',
        fileId: route.query.fileId || '',
      });
    } catch (error) {
      console.error('解析图表数据失败:', error);
    }
  }

  // 处理普通文本跳转
  if (route.query.showPreview === 'true') {
    applyHistoryContext({
      userInput: route.query.userInput ? decodeURIComponent(route.query.userInput) : '',
      aiResponse: route.query.aiResponse ? decodeURIComponent(route.query.aiResponse) : '',
      showPreview: true,
      fileId: route.query.fileId || '',
    });
  }

  // 监听自定义事件（用于从历史记录跳转）
  window.addEventListener('showHistoryChart', (event) => {
    const { chartData, userInput, fileId, showAnalysis } = event.detail;
    applyHistoryContext({
      chartData,
      userInput,
      fileId,
      showAnalysis,
    });
  });

  // 监听普通文本跳转事件
  window.addEventListener('showHistoryChat', (event) => {
    const { userInput, aiResponse, fileId, showPreview } = event.detail;
    applyHistoryContext({
      userInput,
      aiResponse,
      fileId,
      showPreview,
    });
  });
});
</script>



<style lang="scss" scoped>
.ai-assistant {
  width: 100%;
  height: 100%;
  background: #F7FAFF; // paint_2:8217
  border-radius: 10px;
  display: flex;
  flex-direction: column;
  gap: 0;
  overflow: hidden;
  min-width: 950px;
}

.ai-left-section {
  width: 100%;
  display: flex;
  flex-direction: row; // 水平排列
  gap: 0;
  overflow: hidden;
  flex: 1;
  min-height: 0;
}

.panel-resize-handle {
  width: 12px;
  cursor: col-resize;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  align-self: stretch;
  position: relative;
  transition: background 0.2s, opacity 0.2s;
  opacity: 0.4;
  margin: 0 12px;

  &::before {
    content: '';
    width: 2px;
    height: 60%;
    border-left: 1px dashed #bfc8e0;
    border-right: 1px dashed #bfc8e0;
    border-radius: 1px;
  }

  &:hover {
    opacity: 1;
  }
}

:global(.resizing-panel) {
  cursor: col-resize;
  user-select: none;
}

.left-wrap {
  min-width: 548px;
  flex: 1;
  display: flex;
  flex-direction: column; // section-header 和 ai-left-panel 上下结构
  overflow: hidden;
  border-radius: 10px;
}

.section-header {
  width: 100%;
  background: #FFFFFF; // paint_2:8513[0] - 设计稿背景是白色
  border-bottom: 1px solid rgba(0, 0, 0, 0); // paint_2:8619
  box-shadow: 0px 2px 3px 0px rgba(0, 0, 0, 0.04); // effect_2:8621
  padding: 20px 20px 10px; // 设计稿padding
  flex-shrink: 0;

  .ai-controls {
    height: 40px; // 设计稿高度
    display: flex;
    align-items: center;
    gap: 8px; // 不使用gap，使用固定位置
    flex-wrap: nowrap;
    position: relative;

    .llm-select {
      flex: 1;
      min-width: 200px;
      max-width: 270px; // 设计稿最大宽度

      // 调整 el-select 内部输入框样式
      :deep(.el-input__wrapper) {
        height: 40px; // 设计稿高度
        border: 1px solid #DCDEE0; // paint_2:9012
        border-radius: 6px; // 设计稿borderRadius
        background: #ffffff; // paint_2:8531
        box-shadow: none;
        padding: 0 10px;
        padding-right: 30px; // 为下拉箭头留出空间

        &:hover {
          box-shadow: none;
        }

        &.is-focus {
          box-shadow: 0 0 0 1px #4B8AF6 inset; // paint_2:8740
          border-color: #4B8AF6;
        }
      }

      :deep(.el-input__inner) {
        height: 40px;
        line-height: 40px;
        font-size: 14px;
        color: #222222; // paint_2:8439
        // 文本溢出省略
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;

        &::placeholder {
          color: #999999; // paint_2:9018
        }
      }

      :deep(.el-input__suffix) {
        .el-select__caret {
          color: #999999;
        }
      }
    }

    .file-select {
      flex: 1;
      min-width: 200px;
      max-width: 270px;

      // 调整 el-select 内部输入框样式
      :deep(.el-input__wrapper) {
        height: 40px; // 设计稿高度
        border: 1px solid #DCDEE0; // paint_2:9012
        border-radius: 6px; // 设计稿borderRadius
        background: #ffffff; // paint_2:8531
        box-shadow: none;
        padding: 0 10px;
        padding-right: 30px; // 为下拉箭头留出空间

        &:hover {
          box-shadow: none;
        }

        &.is-focus {
          box-shadow: 0 0 0 1px #4B8AF6 inset; // paint_2:8740
          border-color: #4B8AF6;
        }
      }

      :deep(.el-input__inner) {
        height: 40px;
        line-height: 40px;
        font-size: 14px;
        color: #222222; // paint_2:8439
        // 文本溢出省略
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;

        &::placeholder {
          color: #999999; // paint_2:9018
        }
      }

      :deep(.el-input__suffix) {
        .el-select__caret {
          color: #999999;
        }
      }
    }

  }

  .ai-controls-actions {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-top: 12px;

    .action-btn {
      height: 32px;
      padding: 0 16px;
      border: none;
      background: transparent;
      color: #4B8AF6;
      font-size: 14px;
      cursor: pointer;
      white-space: nowrap;
      transition: all 0.3s;

      &:hover:not(:disabled) {
        color: #3b7ae6;
        text-decoration: underline;
      }

      &:disabled {
        color: #9CA3AF;
        cursor: not-allowed;
        opacity: 0.6;
      }
    }

    .restore-btn {
      background: #4B8AF6;
      color: #fff;
      border-radius: 6px;
      min-width: 96px;

      &:hover:not(:disabled) {
        color: #fff;
        background: #3b7ae6;
        text-decoration: none;
      }

      &:disabled {
        background: #9CA3AF;
        color: #fff;
      }
    }

    .current-model-status {
      display: flex;
      align-items: center;
      gap: 8px;
      padding: 6px 12px;
      background: #F5F7FA;
      border-radius: 6px;
      font-size: 14px;

      .status-indicator {
        width: 8px;
        height: 8px;
        border-radius: 50%;
        flex-shrink: 0;

        &.online {
          background: #10B981;
        }

        &.offline {
          background: #9CA3AF;
        }

        &.testing {
          background: #F59E0B;
          animation: pulse 1.5s infinite;
        }
      }

      .status-text {
        color: #1F2937;
        white-space: nowrap;
      }
    }
  }
}

.ai-left-panel {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  background: #F9FAFB; // paint_2:8513[0]
  overflow: hidden;
  min-height: 0;
}

.ai-right-panel {
  width: 450px;
  display: flex;
  flex-direction: column;
  background: #ffffff; // paint_2:8245
  border-radius: 10px;
  overflow: hidden;
  flex: 0 0 450px;
}

.preview-card {
  background: #F9FAFB; // paint_2:8513[0]
  display: flex;
  flex-direction: column;
  height: 100%;
  overflow: hidden;
  padding: 0;
}

.ai-chat-card {
  background: #ffffff; // paint_2:8245
  border-radius: 10px;
  display: flex;
  flex-direction: column;
  height: 100%;
  overflow: hidden;
}

.preview-card-header {
  width: 100%;
  padding: 0 20px 10px; // 增加padding以容纳tab和pill
  background: transparent;
  display: flex;
  flex-direction: column;
  gap: 12px;
  flex-shrink: 0;
  position: relative;

  .preview-tabs {
    display: flex;
    gap: 0;
    flex-shrink: 0;
    border-bottom: 1px solid #E9EBF2;

    .preview-tab {
      padding: 8px 16px;
      border: none;
      background: transparent;
      cursor: pointer;
      font-size: 14px;
      white-space: nowrap;
      color: #666666;
      position: relative;
      transition: color 0.3s;

      &:hover {
        color: #4B8AF6;
      }

      &.active {
        color: #4B8AF6;

        &::after {
          content: '';
          position: absolute;
          bottom: -1px;
          left: 0;
          right: 0;
          height: 2px;
          background: #4B8AF6;
        }
      }
    }
  }

}

.modification-result-bar {
  width: 100%;
  background: #f0f7ff;
  border: 1px solid #cfe0ff;
  border-radius: 10px;
  padding: 12px 16px;
  display: flex;
  flex-direction: column;
  gap: 10px;

  .modification-info {
    display: flex;
    align-items: center;
    gap: 12px;

    .modification-icon {
      font-size: 20px;
    }

    .modification-text {
      display: flex;
      flex-direction: column;
      gap: 2px;

      .modification-title {
        font-size: 14px;
        font-weight: 600;
        color: #1f2937;
      }

      .modification-meta {
        font-size: 13px;
        color: #4b5563;
      }
    }
  }

  .modification-actions {
    display: flex;
    flex-wrap: wrap;
    gap: 12px;
    align-items: center;

    .modification-email-group {
      display: flex;
      gap: 8px;
      flex-wrap: wrap;
      align-items: center;

      .modification-email-input {
        padding: 8px 12px;
        border: 1px solid #d1d5db;
        border-radius: 6px;
        font-size: 13px;
        min-width: 220px;

        &:disabled {
          background: #f5f5f5;
          cursor: not-allowed;
        }
      }

      .modification-email-btn {
        background: #10b981;
        color: #fff;
        border: none;
        border-radius: 6px;
        padding: 8px 14px;
        cursor: pointer;
        font-size: 13px;
        transition: background 0.2s;

        &:hover:not(:disabled) {
          background: #0b8f63;
        }

        &:disabled {
          background: #9ca3af;
          cursor: not-allowed;
        }
      }
    }
  }

  .modification-email-status {
    font-size: 12px;
    margin: 0;

    &.status-info {
      color: #1d4ed8;
    }

    &.status-success {
      color: #059669;
    }

    &.status-error {
      color: #dc2626;
    }
  }
}

.preview-card-body {
  flex: 1;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.preview-pane {
  display: none;
  flex: 1;
  overflow: auto;
  padding-bottom: 10px;

  // 滚动条样式
  &::-webkit-scrollbar {
    width: 3px;
    height: 3px;
  }

  &::-webkit-scrollbar-thumb {
    background: #D1D5DB;
    border-radius: 3px;
    transition: background 0.2s;

    &:hover {
      background: #9CA3AF;
    }
  }

  &::-webkit-scrollbar-track {
    background: transparent;
    border-radius: 3px;
  }

  .analysis-result-container {
    height: 100%;
    display: flex;
    flex-direction: column;
    gap: 16px;

    .analysis-result-card,
    .analysis-chart-card {
      background: #ffffff;
      border: 1px solid #E5E7EB;
      border-radius: 12px;
      padding: 10px;
    }

    .analysis-result-card {
      .analysis-result-header {
        display: flex;
        justify-content: space-between;
        align-items: center;
        margin-bottom: 12px;

        h5 {
          margin: 0;
          font-size: 16px;
          font-weight: 600;
          color: #1F2937;
        }

        .analysis-meta {
          font-size: 13px;
          color: #6B7280;
        }
      }

      .analysis-text {
        font-size: 14px;
        color: #374151;
        line-height: 1.8;
      }
    }

    .analysis-chart-card {
      display: flex;
      flex-direction: column;
      gap: 12px;

      .chart-title {
        font-size: 15px;
        font-weight: 600;
        color: #1d39c4;
      }

      .chart-container {
        width: 100%;
        min-height: 320px;

        canvas {
          width: 100%;
          height: 100%;
        }
      }

      .download-chart-btn {
        align-self: flex-end;
        padding: 8px 16px;
        border-radius: 999px;
        border: 1px solid #cfe0ff;
        background: #eef4ff;
        color: #1d4ed8;
        font-size: 13px;
        cursor: pointer;
        transition: all 0.2s;

        &:hover {
          background: #dbe8ff;
          border-color: #b5d3ff;
        }
      }
    }
  }
}

.preview-pane.active {
  display: flex;
  flex-direction: column;
}

.preview-card {
  background: white;
  height: 100%;
  display: flex;
  flex-direction: column;

  .preview-card-body {
    flex: 1;
    overflow: hidden;
    padding: 0;
    display: flex;
    flex-direction: column;
    background: #ffffff; // paint_2:8513[1]

    .preview-pane {
      flex: 1;
      display: flex;
      flex-direction: column;
      overflow: hidden;

      .inline-preview-shell {
        height: 100%;
        display: flex;
        flex-direction: column;

        .inline-preview-header {
          padding: 0 20px 10px;
          flex-shrink: 0;
          min-width: 0;
          display: flex;
          justify-content: space-between;
          align-items: flex-start;

          .header-content {
            min-width: 0;
            flex: 1;
          }

          .inline-preview-title {
            font-size: 16px;
            font-weight: 600;
            color: #1E40AF; // 深蓝色
            margin-bottom: 8px;
            white-space: nowrap;
            overflow: hidden;
            text-overflow: ellipsis;
          }

          .inline-preview-meta {
            font-size: 13px;
            color: #6B7280;
            white-space: nowrap;
          }

          .fullscreen-btn {
            background: transparent;
            border: none;
            color: #4B8AF6;
            font-size: 13px;
            cursor: pointer;
            padding: 4px 8px;
            margin-left: 12px;
            white-space: nowrap;

            &:hover {
              text-decoration: underline;
            }
          }
        }

        .inline-preview-body {
          flex: 1;
          overflow: auto;
          padding: 10px;
          min-height: 0;

          // 滚动条样式
          &::-webkit-scrollbar {
            width: 3px;
            height: 3px;
          }

          &::-webkit-scrollbar-thumb {
            background: #D1D5DB;
            border-radius: 3px;
            transition: background 0.2s;

            &:hover {
              background: #9CA3AF;
            }
          }

          &::-webkit-scrollbar-track {
            background: transparent;
            border-radius: 3px;
          }
        }

        .inline-preview-footer {
          padding: 12px 16px;
          border-top: 1px solid #f0f0f0;
          display: flex;
          justify-content: space-between;
          align-items: center;
          flex-shrink: 0;

          .inline-pagination {
            display: flex;
            align-items: center;
            gap: 12px;
            flex-shrink: 0; // 防止分页控件被压缩

            .inline-nav-btn {
              padding: 6px 12px;
              border: 1px solid #d9d9d9;
              background: white;
              border-radius: 4px;
              cursor: pointer;
              font-size: 12px;
              white-space: nowrap; // 防止按钮文字折行
              flex-shrink: 0; // 防止按钮被压缩

              &:hover:not(:disabled) {
                border-color: #1890ff;
                color: #1890ff;
              }

              &:disabled {
                opacity: 0.5;
                cursor: not-allowed;
              }
            }

            .inline-pagination-info {
              font-size: 12px;
              color: #595959;
              white-space: nowrap; // 防止分页信息折行
            }
          }

          .inline-sheet-select {
            display: flex;
            align-items: center;
            gap: 8px;
            flex-shrink: 0; // 防止选择框被压缩

            label {
              font-size: 12px;
              color: #595959;
              white-space: nowrap; // 防止标签折行
            }

            :deep(.el-select) {
              min-width: 100px; // 设置选择框最小宽度

              .el-input__wrapper {
                padding: 4px 8px;
                border: 1px solid #d9d9d9;
                border-radius: 4px;
                box-shadow: none;
                height: auto;
                min-height: 28px;

                &:hover {
                  box-shadow: none;
                }

                &.is-focus {
                  box-shadow: 0 0 0 1px #4B8AF6 inset;
                  border-color: #4B8AF6;
                }
              }

              .el-input__inner {
                font-size: 12px;
                height: auto;
                line-height: 1.5;
              }
            }
          }
        }
      }
    }

    .empty-preview,
    .empty-analysis {
      display: flex;
      align-items: center;
      justify-content: center;
      height: 100%;
      color: #999;
      padding: 40px;
    }

    .preview-table-wrapper {
      width: 100%;
      overflow: auto;
      border-radius: 12px; // 较大的圆角
      border: 1px solid #E5E7EB; // 边框包围圆角

      // 滚动条样式
      &::-webkit-scrollbar {
        width: 3px;
        height: 3px;
      }

      &::-webkit-scrollbar-thumb {
        background: #D1D5DB;
        border-radius: 3px;
        transition: background 0.2s;

        &:hover {
          background: #9CA3AF;
        }
      }

      &::-webkit-scrollbar-track {
        background: transparent;
        border-radius: 3px;
      }

      .preview-table {
        width: 100%;
        border-collapse: separate; // 为了圆角生效
        border-spacing: 0; // 消除单元格间隙
        font-size: 14px;
        background: #ffffff;

        thead {
          position: sticky;
          top: 0;
          z-index: 10;

          th {
            padding: 12px 16px;
            text-align: center;
            font-weight: 700; // 加粗
            font-size: 14px;
            color: #1d39c4; // 用户指定的颜色
            border-bottom: 1px solid #DBEAFE;
            white-space: nowrap;
            background: #f8fbff; // 保持与 thead 一致

            &:first-child {
              text-align: left;
              padding-left: 20px;
            }

            &:last-child {
              padding-right: 20px;
            }
          }
        }

        tbody {
          tr {
            transition: background-color 0.2s;

            // 斑马纹：#f8fbff 和白色交错
            &:nth-child(odd) {
              background: #F8FBFF;
            }

            &:nth-child(even) {
              background: #FFFFFF;
            }

            &:hover {
              background: #F0F7FF; // 悬停高亮
            }

            td {
              padding: 12px 16px;
              white-space: nowrap;
              font-size: 14px;
              color: #333333;
              line-height: 1.5;
              text-align: right; // 数值列默认右对齐
              border-bottom: 1px solid transparent; // 保持高度一致

              &:first-child {
                text-align: left;
                color: #1F2937;
                font-weight: 500; // 第一列稍微加粗
                padding-left: 20px;
              }

              &:last-child {
                padding-right: 20px;
              }
            }
          }
        }
      }
    }
  }
}

.ai-chat-card {
  background: #ffffff; // paint_2:8245
  border-radius: 10px;
  height: 100%;
  display: flex;
  flex-direction: column;
  overflow: hidden;

  .ai-chat-header {
    width: 100%;
    height: 80px; // 设计稿高度
    padding: 0 20px; // 设计稿padding
    border-bottom: 1px solid rgba(0, 0, 0, 0); // paint_2:8619
    display: flex;
    justify-content: space-between;
    align-items: center;
    flex-shrink: 0;
    position: relative;
    // 渐变背景 - 根据设计图 2:02073 图片层
    // 使用淡淡蓝色到淡蓝色的渐变效果
    background: linear-gradient(135deg, #E6F7FF 0%, #4B8AF690 100%);
    // 或者使用更柔和的渐变：
    // background: linear-gradient(135deg, rgba(102, 126, 234, 0.8) 0%, rgba(118, 75, 162, 0.8) 100%);
    // 如果需要背景图片，可以使用：
    // background-image: url('https://image-resource.mastergo.com/...');
    // background-size: cover;
    // background-position: center;

    .chat-header-title {
      font-size: 18px;
      font-weight: 500;
      color: #1F2937; // paint_2:8294
      margin: 0;
      padding: 0;
      position: relative;
      z-index: 1; // 确保文字在渐变背景之上
    }

    .reset-btn {
      width: 90px; // 设计稿宽度
      height: 40px; // 设计稿高度
      background: #4B8AF6; // paint_2:8740
      color: #ffffff; // paint_2:8531
      border: 1px solid #4B8AF6; // paint_2:8740
      border-radius: 6px; // 设计稿borderRadius
      cursor: pointer;
      font-size: 14px;
      white-space: nowrap;
      flex-shrink: 0;
      transition: all 0.3s;
      box-shadow: 0px 1px 10px 0px rgba(75, 138, 246, 0.2); // effect_2:02095
      position: relative;
      z-index: 1; // 确保按钮在渐变背景之上

      &:hover {
        background: #3b7ae6;
      }
    }
  }


  .chat-messages-wrapper {
    flex: 1;
    overflow: hidden;
    display: flex;
    flex-direction: column;
    min-height: 0;
  }

  .chat-messages {
    flex: 1;
    overflow-y: auto;
    padding: 20px; // 设计稿padding
    min-height: 0;

    // 滚动条样式
    &::-webkit-scrollbar {
      width: 3px;
    }

    &::-webkit-scrollbar-thumb {
      background: #D1D5DB;
      border-radius: 3px;
      transition: background 0.2s;

      &:hover {
        background: #9CA3AF;
      }
    }

    &::-webkit-scrollbar-track {
      background: transparent;
      border-radius: 3px;
    }

    :deep(.message) {
      position: relative;
      margin-bottom: 24px; // 增加间距
      font-size: 14px;
      line-height: 1.6;
      word-break: break-word;
      max-width: 85%; // 限制最大宽度
      width: fit-content; // 宽度自适应内容
      clear: both; // 兼容

      // 用户消息样式
      &.user {
        align-self: flex-end; // Flex布局下靠右
        background: #F4F7FF; // 浅蓝色背景 paint_2:8832
        color: #333333; // 深色文字，更易读
        border-radius: 12px 12px 0 12px; // 右下角直角
        padding: 0; // padding 由内部元素控制，或者是为了放置文件卡片
        text-align: left;
        box-shadow: 0 1px 2px rgba(0, 0, 0, 0.05);
        border: 1px solid #E3EBFF;

        // 文件卡片区域 (通过 data-filename)
        &[data-filename]::before {
          content: attr(data-filename);
          display: flex;
          align-items: center;
          height: 44px;
          margin: 0;
          padding: 0 16px 0 40px; // 左侧留给图标
          border-bottom: 1px solid #E3EBFF;
          background-color: #FFFFFF;
          background-image: url('@/assets/image/listIcon.svg');
          background-repeat: no-repeat;
          background-position: 12px center;
          background-size: 20px 20px; // 稍微大一点的图标
          border-radius: 12px 12px 0 0;
          color: #1F2937;
          font-weight: 500;
          font-size: 13px;
          white-space: nowrap;
          overflow: hidden;
          text-overflow: ellipsis;
          max-width: 100%;
          box-sizing: border-box;
        }

        // 没有文件名时隐藏
        &[data-filename=""]::before,
        &:not([data-filename])::before {
          display: none;
          content: none; // 确保不占用空间
          border-bottom: none;
        }

        // 纯文本内容调整
        // 由于这是纯文本节点，我们通过设置 message 的 padding 来控制文本位置
        // 如果有文件卡片，文本会有 padding-top
        padding: 12px 16px;

        // 如果有文件卡片，内容区域需要配合
        &[data-filename]:not([data-filename=""]) {
          padding-top: 12px; // 恢复正常 padding
          display: flex;
          flex-direction: column;
          // width: 100%; // 移除 width: 100% 防止撑开容器
          min-width: 200px; // 给文件卡片一点最小宽度
        }
      }

      // AI 消息样式
      &.ai {
        align-self: flex-start; // Flex布局下靠左
        background: #F5F7FA; // 浅灰背景
        color: #1F2937;
        border-radius: 12px 12px 12px 0; // 左下角直角
        padding: 10px;
        margin-left: 36px; // 减小左边距，适配小头像
        position: relative;

        // AI 头像
        &::before {
          content: '';
          position: absolute;
          left: -36px; // 对应 margin-left
          top: 0;
          width: 24px; // 缩小头像
          height: 24px;
          border-radius: 50%;
          background-color: #fff;
          background-image: url('@/assets/image/aiIcon.svg');
          background-repeat: no-repeat;
          background-position: center;
          background-size: 16px 16px; // 缩小图标
          box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
        }
      }

      // 进度消息样式
      &.progress-message {
        align-self: flex-start; // Flex布局下靠左
        background: #fff; // 白色背景卡片
        border: 1px solid #E9EBF2;
        box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
        padding: 16px;
        margin-left: 36px; // 减小左边距
        border-radius: 12px;
        width: fit-content;
        min-width: 260px; // 稍微减小最小宽度防止溢出
        max-width: calc(100% - 56px); // 防止撑出容器 (40px margin + padding)

        // AI 头像 (复用 ai 的头像样式)
        &::before {
          content: '';
          position: absolute;
          left: -36px;
          top: 0;
          width: 24px;
          height: 24px;
          border-radius: 50%;
          background-color: #fff;
          background-image: url('@/assets/image/aiIcon.svg');
          background-repeat: no-repeat;
          background-position: center;
          background-size: 16px 16px;
          box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
        }

        .progress-stages {
          display: flex;
          flex-direction: column;
          gap: 0;
          margin-bottom: 8px;
          max-height: 300px; // 限制最大高度
          overflow-y: auto; // 允许内部滚动

          // 滚动条样式优化
          &::-webkit-scrollbar {
            width: 3px;
            height: 3px;
          }

          &::-webkit-scrollbar-thumb {
            background: #D1D5DB;
            border-radius: 3px;
            transition: background 0.2s;

            &:hover {
              background: #9CA3AF;
            }
          }

          &::-webkit-scrollbar-track {
            background: transparent;
            border-radius: 3px;
          }

          .progress-stage-item {
            position: relative;
            padding-left: 24px;
            padding-bottom: 20px;
            animation: slideIn 0.4s ease-out backwards; // 逐条显示的动画

            &:last-child {
              padding-bottom: 0;

              // 最后一个项目（当前进度）的圆点增加呼吸效果
              &::before {
                content: ''; // 确保 content 存在
                position: absolute; // 确保定位
                left: 4px; // 确保位置
                top: 6px; // 确保位置
                width: 10px; // 确保尺寸
                height: 10px; // 确保尺寸
                border-radius: 50%; // 确保形状
                background: #4B8AF6;
                box-shadow: 0 0 0 4px rgba(75, 138, 246, 0.2);
                animation: pulse 1.5s infinite;
                z-index: 10; // 提高 z-index 确保在最上层
              }

              .stage-text {
                color: #1F2937;
                font-weight: 500;
              }
            }

            // 圆点 (蓝色实心圆点，带光晕)
            &::before {
              content: '';
              position: absolute;
              left: 4px;
              top: 6px; // 微调对齐
              width: 10px;
              height: 10px;
              border-radius: 50%;
              background: #4B8AF6; // 实心蓝色
              box-shadow: 0 0 0 2px rgba(75, 138, 246, 0.1); // 浅蓝色光晕
              z-index: 2;
            }

            // 连接线 (蓝色虚线) - 使用 top 和 bottom 确保跟随内容高度
            &::after {
              content: '';
              position: absolute;
              left: 9px; // 位于圆点水平中心
              top: 16px; // 从圆点下方开始
              bottom: -6px; // 延伸到 item 底部，稍微超出以连接到下一个圆点
              width: 0;
              border-left: 1px dashed #4B8AF6; // 蓝色虚线
              z-index: 1;
              opacity: 0.6;
            }

            &:last-child::after {
              display: none;
            }

            .stage-text {
              font-size: 14px;
              color: #6B7280; // 历史记录颜色稍浅
              line-height: 1.5;
              font-weight: 400;
              position: relative;
              transition: color 0.3s;
            }
          }
        }


        .ai-response-text {
          margin-top: 16px;
          padding-top: 16px;
          border-top: 1px solid #F3F4F6;
          color: #1F2937;
          font-size: 14px;
          line-height: 1.6;
        }

        // SQL 代码块样式优化
        .stage-sql-container {
          margin: 8px 0 8px 0; // 与 stage-text 对齐
          background: #F8FAFC;
          border-radius: 6px;
          padding: 8px;
          border: 1px solid #EEF2FF;

          .stage-sql-label {
            font-size: 12px;
            color: #6B7280;
            margin-bottom: 4px;
          }

          .stage-sql-code {
            font-family: monospace;
            font-size: 12px;
            color: #4B5563;
            white-space: pre-wrap;
            word-break: break-all;
            margin: 0;
          }
        }

        // 结果表格预览样式优化
        .stage-result-container {
          margin: 8px 0 8px 0; // 与 stage-text 对齐

          .stage-result-label {
            font-size: 12px;
            color: #6B7280;
            margin-bottom: 4px;
          }

          .preview-table-wrapper {
            max-height: 200px;
            overflow: auto;
            border: 1px solid #E5E7EB;
            border-radius: 4px;

            // 滚动条样式
            &::-webkit-scrollbar {
              width: 3px;
              height: 3px;
            }

            &::-webkit-scrollbar-thumb {
              background: #D1D5DB;
              border-radius: 3px;
              transition: background 0.2s;

              &:hover {
                background: #9CA3AF;
              }
            }

            &::-webkit-scrollbar-track {
              background: transparent;
              border-radius: 3px;
            }

            table {
              width: 100%;
              border-collapse: collapse;
              font-size: 12px;
              background: #ffffff;

              thead {
                background: #F9FAFB;

                th {
                  padding: 8px 12px;
                  text-align: left;
                  font-weight: 500;
                  font-size: 12px;
                  color: #1F2937;
                  border-bottom: 1px solid #E5E7EB;
                  white-space: nowrap;
                }
              }

              tbody {
                tr {
                  border-bottom: 1px solid #F3F4F6;

                  &:nth-child(even) {
                    background: #FAFBFC;
                  }

                  &:nth-child(odd) {
                    background: #FFFFFF;
                  }

                  td {
                    padding: 8px 12px;
                    white-space: nowrap;
                    font-size: 12px;
                    color: #374151;
                    line-height: 1.5;
                  }
                }
              }
            }
          }
        }
      }

      &.empty-state {
        background: transparent;
        padding: 0 20px; // 对齐
        margin: 20px 0;
        align-self: stretch; // 占满宽度，或者 center
        text-align: left;
        width: 100%; // 确保不收缩
        max-width: 100%;

        p {
          color: #6B7280;
          margin-bottom: 12px;
        }

        ul {
          padding-left: 20px;

          li {
            color: #6B7280;
            margin-bottom: 8px;
            list-style-type: disc;

            &::marker {
              color: #4B8AF6;
            }
          }
        }

        &::before {
          display: none; // 没有头像
        }
      }
    }
  }

  .chat-input {
    flex-direction: column;
    padding: 20px; // 设计稿padding
    border-top: none;
    flex-shrink: 0;
    min-width: 0;
    position: relative;

    textarea {
      width: 100%;
      height: 148px; // 设计稿高度
      border: 1px solid #DCDEE0; // paint_2:8260
      border-radius: 12px; // 设计稿borderRadius
      padding: 16px; // 上左右内边距
      padding-bottom: 60px; // 底部为按钮留出空间（按钮高度36px + 间距12px + 一些余量）
      resize: none;
      font-size: 14px;
      color: #222222; // paint_2:8439
      background: #ffffff; // paint_2:8245
      transition: border-color 0.3s;
      box-sizing: border-box; // 确保padding包含在宽度内

      &::placeholder {
        color: #9CA3AF; // paint_2:8269
      }

      &:focus {
        outline: none;
        border-color: #4B8AF6; // paint_2:8740
      }
    }

    .submit-btn {
      position: absolute;
      right: 32px; // chat-input的padding(20px) + 按钮距离textarea的距离(12px)
      bottom: 32px; // chat-input的padding(20px) + 按钮距离textarea的距离(12px)
      min-width: 88px; // 最小宽度
      height: 36px; // 设计稿高度
      background: #4B8AF6; // 蓝色背景
      color: #ffffff; // 白色文字
      border: none;
      border-radius: 6px; // 设计稿borderRadius
      cursor: pointer;
      font-size: 14px;
      white-space: nowrap;
      display: flex;
      align-items: center;
      justify-content: center;
      gap: 6px; // 图标和文字之间的间距
      padding: 0 16px; // 左右内边距
      transition: all 0.3s;

      .send-icon {
        width: 18px;
        height: 18px;
        flex-shrink: 0;
        display: block;
      }

      span {
        font-size: 14px;
        line-height: 1;
      }

      &:hover:not(:disabled) {
        background: #3b7ae6; // hover时稍深的蓝色
      }

      &:active:not(:disabled) {
        background: #2d6cd9; // 点击时更深的蓝色
      }

      &:disabled {
        background: #E9EBF2; // 禁用时灰色背景
        color: #9CA3AF; // 禁用时灰色文字
        cursor: not-allowed;
        opacity: 0.6; // 降低透明度，使其看起来置灰

        .send-icon {
          opacity: 0.5; // 图标也降低透明度
        }
      }
    }
  }
}

@keyframes slideIn {
  from {
    opacity: 0;
    transform: translateY(5px);
  }

  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes pulse {
  0% {
    box-shadow: 0 0 0 0 rgba(75, 138, 246, 0.4);
  }

  70% {
    box-shadow: 0 0 0 6px rgba(75, 138, 246, 0);
  }

  100% {
    box-shadow: 0 0 0 0 rgba(75, 138, 246, 0);
  }
}
</style>
