<template>
  <div class="file-management">
    <div v-if="!showPreview" class="file-list-view">
      <div class="search-section">
        <div class="search-form">
          <div class="search-row">
            <div class="search-item">
              <label>文件名称：</label>
              <input type="text" v-model="searchParams.fileName" placeholder="请输入文件名" @keyup.enter="handleSearch" />
            </div>
            <div class="search-item">
              <label>上传状态：</label>
              <select v-model="searchParams.uploadStatus">
                <option value="">全部状态</option>
                <option value="0">处理中</option>
                <option value="1">成功</option>
                <option value="2">失败</option>
              </select>
            </div>
            <div class="search-actions">
              <button class="search-btn" @click="handleSearch">搜索</button>
              <button class="reset-btn" @click="handleReset">重置</button>
            </div>
          </div>
        </div>
      </div>

      <div class="content-wrapper">
        <div class="upload-section">
          <button class="upload-btn" @click="showUploadModal = true">
            <svg class="upload-icon" width="16" height="16" viewBox="0 0 16 16" fill="none"
              xmlns="http://www.w3.org/2000/svg">
              <path d="M8 2L8 12" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" />
              <path d="M3 7L8 2L13 7" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"
                stroke-linejoin="round" />
              <path d="M2 14L14 14" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" />
            </svg>
            <span>上传文件</span>
          </button>
        </div>

        <div class="file-table-container">
          <div class="table-wrapper">
            <table class="file-table">
              <thead>
                <tr>
                  <th>序号</th>
                  <th>文件名称</th>
                  <th>文件大小</th>
                  <th>文件类型</th>
                  <th>上传状态</th>
                  <th>操作</th>
                </tr>
              </thead>
              <tbody>
                <tr v-if="loading">
                  <td colspan="6" class="text-center">加载中...</td>
                </tr>
                <tr v-else-if="fileList.length === 0">
                  <td colspan="6" class="text-center">暂无文件，请上传文件</td>
                </tr>
                <tr v-else v-for="(file, index) in fileList" :key="file.fileId">
                  <td class="file-index-cell">{{ (currentPage - 1) * pageSize + index + 1 }}</td>
                  <td class="file-name-cell" :title="file.fileName">{{ file.fileName }}</td>
                  <td class="file-size-cell">{{ formatFileSize(file.fileSize) }}</td>
                  <td class="file-type-cell">{{ getFileType(file.fileName) }}</td>
                  <td>
                    <span :class="`file-status-cell file-status-${file.uploadStatus || 1}`">
                      {{ getUploadStatusName(file.uploadStatus) }}
                    </span>
                  </td>
                  <td class="file-actions-cell">
                    <button class="file-action-btn preview-btn" @click="previewFile(file.fileId)">预览</button>
                    <button class="file-action-btn ai-btn" @click="analyzeFile(file.fileId)">AI分析</button>
                    <button class="file-action-btn download-btn" @click="downloadFile(file)">下载</button>
                    <button class="file-action-btn delete-btn" @click="deleteFile(file.fileId)">删除</button>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
          <div class="pagination-container" v-if="total > 0">
            <CommonPagination v-model:currentPage="currentPage" v-model:pageSize="pageSize" :total="total"
              :total-pages="totalPages" :page-size-options="[10, 20, 50, 100]" :show-page-numbers="false"
              @page-change="changePage" @page-size-change="handlePageSizeChange"
              @invalid-jump="handlePaginationInvalidJump" />
          </div>
        </div>
      </div>
    </div>

    <div v-else class="file-preview-view">
      <div class="preview-view-content">
        <div class="excel-preview-container" v-if="previewFileId">
          <div class="preview-toolbar">
            <div class="toolbar-info">
              <p class="toolbar-label">文件预览</p>
              <h3 class="toolbar-title">{{ excelInfo?.fileName || '加载中...' }}</h3>
              <div class="toolbar-meta">
                工作表: {{ currentSheetName }} · 每页 {{ excelPreviewState.pageSize }} 行
                <span v-if="excelPreviewState.totalRecords">· 共 {{ excelPreviewState.totalRecords }} 行</span>
              </div>
            </div>
            <div class="toolbar-actions">
              <button class="ghost-btn" @click="closePreview">‹ 返回文件列表</button>
              <button class="ghost-btn icon-btn" @click="closePreview">×</button>
            </div>
          </div>

          <div class="preview-table-card">
            <div class="table-card-header">
              <div class="table-card-title">
                <span>{{ currentSheetName }}</span>
                <span class="table-card-meta">
                  第 {{ previewStartRecord }}-{{ previewEndRecord }} 行 · 共 {{ excelPreviewState.totalRecords || 0 }} 行
                </span>
              </div>
              <button class="ghost-btn primary" @click="openFullscreen" :disabled="!previewFileId">
                全屏查看
              </button>
            </div>
            <div class="preview-table-wrapper">
              <table class="preview-table enhanced-table">
                <thead>
                  <tr>
                    <th v-for="header in excelPreviewState.headers" :key="header.dbFieldName || header.originalHeader"
                      :title="header.dbFieldName">
                      {{ header.originalHeader }}
                    </th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-if="excelPreviewState.dataRows.length === 0">
                    <td :colspan="excelPreviewState.headers.length || 1" class="empty-data">
                      暂无数据
                    </td>
                  </tr>
                  <tr v-else v-for="(row, rowIndex) in excelPreviewState.dataRows" :key="rowIndex">
                    <td v-for="header in excelPreviewState.headers" :key="header.dbFieldName || header.originalHeader">
                      {{ formatCellValue(row[header.dbFieldName]) }}
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>

          <div class="preview-footer">
            <CommonPagination :current-page="excelPreviewState.currentPage" :total-pages="excelPreviewState.totalPages"
              :total="excelPreviewState.totalRecords" :page-size="excelPreviewState.pageSize"
              :show-page-size-select="false" :show-jump="false" :page-size-options="[excelPreviewState.pageSize]"
              :info-text="previewPaginationInfo" @page-change="goPreviewPage" />
            <div class="sheet-pill-group" v-if="excelPreviewState.sheets.length > 1">
              <button v-for="(sheet, index) in excelPreviewState.sheets" :key="index" class="sheet-pill"
                :class="{ active: index === excelPreviewState.currentSheetIndex }" @click="changeSheet(index)" :title="(sheet.sheetName || `Sheet${index + 1}`) +
                  (sheet.totalRows ? `（${sheet.totalRows}行）` : '')
                  ">
                {{ sheet.sheetName || `Sheet${index + 1}` }}
              </button>
            </div>
          </div>

          <!-- 加载提示 -->
          <div class="loading-overlay" v-if="excelLoading">
            <div class="loading-spinner"></div>
            <div class="loading-text">正在加载Excel数据...</div>
          </div>

          <!-- 错误提示 -->
          <div class="error-overlay" v-if="excelError">
            <div class="error-content">
              <div class="error-icon">⚠️</div>
              <div class="error-message">{{ excelError }}</div>
              <button class="retry-btn" @click="retryPreview">重试</button>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 上传文件模态框 -->
    <div v-if="showUploadModal" class="modal-overlay" @click="showUploadModal = false">
      <div class="modal-content" @click.stop>
        <div class="modal-header">
          <h3>上传文件</h3>
          <button class="close-btn" @click="showUploadModal = false">&times;</button>
        </div>
        <div class="modal-body">
          <input type="file" ref="fileInputRef" accept=".xlsx,.xls,.csv" multiple @change="handleFileSelect" />
          <div class="upload-progress" v-if="uploadingFiles.length > 0">
            <div v-for="(file, index) in uploadingFiles" :key="index" class="upload-item">
              <div>{{ file.name }}</div>
              <div class="progress-bar">
                <div class="progress-fill" :style="{ width: file.progress + '%' }"></div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onBeforeUnmount, computed } from 'vue';
import { useRouter } from 'vue-router';
import {
  getFileList,
  uploadFile,
  downloadFile as downloadFileApi,
  deleteFile as deleteFileApi,
  previewExcel,
} from '@/api/file';
import showMessage from '@/utils/message';
import CommonPagination from '@/components/CommonPagination.vue';

const router = useRouter();

// ========== 列表与上传状态 ==========
const fileList = ref([]);
const loading = ref(false);
const currentPage = ref(1);
const pageSize = ref(20);
const total = ref(0);
const totalPages = ref(1);
const showPreview = ref(false);
const showUploadModal = ref(false);
const fileInputRef = ref(null);
const uploadingFiles = ref([]);
const previewFileId = ref(null);

// ========== Excel 预览状态 ==========
const excelInfo = ref(null);
const excelLoading = ref(false);
const excelError = ref('');
const excelPreviewState = reactive({
  currentPage: 1,
  pageSize: 20,
  totalPages: 1,
  totalRecords: 0,
  currentSheetIndex: 0,
  sheets: [],
  headers: [],
  dataRows: [],
});

const previewStartRecord = computed(() => {
  if (excelPreviewState.totalRecords === 0) return 0;
  return (excelPreviewState.currentPage - 1) * excelPreviewState.pageSize + 1;
});

const previewEndRecord = computed(() => {
  const end = excelPreviewState.currentPage * excelPreviewState.pageSize;
  return Math.min(end, excelPreviewState.totalRecords);
});

const previewPaginationInfo = computed(() => {
  if (!excelPreviewState.totalRecords) {
    return '暂无数据';
  }
  return `第 ${previewStartRecord.value}-${previewEndRecord.value} 行，共 ${excelPreviewState.totalRecords} 行`;
});

const currentSheetName = computed(() => {
  if (excelPreviewState.sheets && excelPreviewState.sheets.length > 0) {
    const sheet = excelPreviewState.sheets[excelPreviewState.currentSheetIndex];
    return sheet?.sheetName || `Sheet${excelPreviewState.currentSheetIndex + 1}`;
  }
  return 'Sheet1';
});

const searchParams = reactive({
  fileName: '',
  uploadStatus: '',
});

/** 拉取文件列表并同步分页信息 */
const loadFileList = async () => {
  loading.value = true;
  try {
    const res = await getFileList({
      pageNum: currentPage.value,
      pageSize: pageSize.value,
      ...searchParams,
    });
    if (res.code === 200) {
      fileList.value = res.data.records || [];
      total.value = res.data.total || 0;
      totalPages.value = res.data.pages || 1;
      currentPage.value = res.data.current || 1;
    }
  } catch (error) {
    showMessage(error.message || '加载文件列表失败', 'error');
  } finally {
    loading.value = false;
  }
};

/** 搜索：重置页码后重新拉取 */
const handleSearch = () => {
  currentPage.value = 1;
  loadFileList();
};

/** 重置筛选条件 */
const handleReset = () => {
  searchParams.fileName = '';
  searchParams.uploadStatus = '';
  currentPage.value = 1;
  loadFileList();
};

/** 翻页控制 */
const changePage = (page) => {
  if (page >= 1 && page <= totalPages.value) {
    currentPage.value = page;
    loadFileList();
  }
};

/** pageSize 变化 */
const handlePageSizeChange = (size) => {
  pageSize.value = size;
  currentPage.value = 1;
  loadFileList();
};

const handlePaginationInvalidJump = ({ max }) => {
  showMessage(`请输入1到${max}之间的页码`, 'error');
};

/** 简单通过扩展名识别文件类型 */
const getFileType = (fileName) => {
  if (!fileName) return '';
  const ext = fileName.split('.').pop()?.toLowerCase();
  return ext || '';
};

/**
 * 多文件上传：串行发送并展示进度。
 * 流程：
 * 1. 记录待上传文件并初始化进度。
 * 2. 逐个调用接口，更新每个文件的 progress。
 * 3. 全部结束后 1s 关闭弹窗并刷新列表。
 */
const handleFileSelect = async (e) => {
  const files = Array.from(e.target.files);
  if (files.length === 0) return;

  // Step 1: 记录每个文件的进度（默认 0%），用于展示骨架条
  uploadingFiles.value = files.map(file => ({ name: file.name, progress: 0 }));

  // Step 2: 逐个上传，串行流程方便控制展示顺序与提示
  for (let i = 0; i < files.length; i++) {
    const file = files[i];
    const formData = new FormData();
    formData.append('file', file);

    try {
      await uploadFile(formData);
      uploadingFiles.value[i].progress = 100;
      showMessage(`${file.name} 上传成功`, 'success');
    } catch (error) {
      showMessage(`${file.name} 上传失败: ${error.message}`, 'error');
    }
  }

  // Step 3: 给用户一个过渡时间再收起弹窗，避免闪烁
  setTimeout(() => {
    showUploadModal.value = false;
    uploadingFiles.value = [];
    if (fileInputRef.value) {
      fileInputRef.value.value = '';
    }
    loadFileList();
  }, 1000);
};

/** 展示内嵌 Excel 预览卡片并加载首屏数据 */
const previewFile = async (fileId) => {
  if (!fileId) return;
  previewFileId.value = fileId;
  showPreview.value = true;
  await loadExcelData();
};

/**
 * 加载 Excel 首屏数据（元信息 + 表格数据，统一通过 previewExcel 获取）。
 */
const loadExcelData = async () => {
  if (!previewFileId.value) return;
  excelLoading.value = true;
  excelError.value = '';
  try {
    await loadExcelPreview();
  } catch (error) {
    excelError.value = error.message || '加载Excel数据失败';
  } finally {
    excelLoading.value = false;
  }
};

/**
 * 拉取特定页/Sheet 的表格数据，并同步分页+sheet 元信息。
 * 注意：sheetIndex 可能来自后端，需要防御空值。
 */
const loadExcelPreview = async () => {
  if (!previewFileId.value) return;
  try {
    const res = await previewExcel(previewFileId.value, {
      page: excelPreviewState.currentPage,
      pageSize: excelPreviewState.pageSize,
      sheetIndex: excelPreviewState.currentSheetIndex,
    });
    if (res.code !== 200 || !res.data) {
      throw new Error(res.message || '获取预览数据失败');
    }
    const data = res.data;

    // Excel 基本信息：由 preview 接口一并返回
    if (data.excelInfo) {
      excelInfo.value = data.excelInfo;
    }

    // 表头 + 行数据：直接赋值给响应式对象，驱动表格更新
    excelPreviewState.headers = data.headers || [];
    excelPreviewState.dataRows = data.dataRows || [];
    excelPreviewState.totalPages = data.paginationInfo?.totalPages || 1;
    excelPreviewState.totalRecords = data.paginationInfo?.totalRecords || 0;
    if (Array.isArray(data.sheets) && data.sheets.length > 0) {
      // Sheet 列表仅在接口返回时才更新，防止旧数据覆盖
      excelPreviewState.sheets = data.sheets;
      excelPreviewState.currentSheetIndex =
        typeof data.currentSheetIndex === 'number'
          ? data.currentSheetIndex
          : excelPreviewState.currentSheetIndex;
    }
  } catch (error) {
    excelError.value = error.message || '获取预览数据失败';
  }
};

/** 通用翻页入口：供分页组件和键盘快捷键复用 */
const goPreviewPage = async (page) => {
  if (page < 1 || page > excelPreviewState.totalPages || page === excelPreviewState.currentPage) return;
  excelPreviewState.currentPage = page;
  await loadExcelPreview();
};

/** Excel 预览翻页：delta=±1，越界时直接 return */
const changePreviewPage = async (delta) => {
  const next = excelPreviewState.currentPage + delta;
  await goPreviewPage(next);
};

/** Sheet 标签切换：避免重复点击，切换后重置页码 */
const changeSheet = async (index) => {
  if (index === excelPreviewState.currentSheetIndex) return;
  if (index < 0 || index >= excelPreviewState.sheets.length) return;
  excelPreviewState.currentSheetIndex = index;
  excelPreviewState.currentPage = 1;
  await loadExcelPreview();
};

/** 打开 FullscreenPreview 页面：传递 fileId + fileName */
const openFullscreen = () => {
  if (!previewFileId.value) return;
  const params = new URLSearchParams({
    fileId: previewFileId.value,
  });
  if (excelInfo.value?.fileName) {
    params.set('fileName', excelInfo.value.fileName);
  }
  const url = `${window.location.origin}/preview?${params.toString()}`;
  window.open(url, '_blank', 'noopener');
};

/** 清空错误并重新加载 Excel 数据 */
const retryPreview = async () => {
  excelError.value = '';
  await loadExcelData();
};

/** 收起预览，释放 state，避免旧数据残留 */
const closePreview = () => {
  showPreview.value = false;
  previewFileId.value = null;
  excelInfo.value = null;
  excelError.value = '';
  excelPreviewState.currentPage = 1;
  excelPreviewState.totalPages = 1;
  excelPreviewState.totalRecords = 0;
  excelPreviewState.currentSheetIndex = 0;
  excelPreviewState.sheets = [];
  excelPreviewState.headers = [];
  excelPreviewState.dataRows = [];
};

// 预览键盘快捷键：Ctrl+← / Ctrl+→ 翻页，Esc 关闭
const handleKeydown = (event) => {
  if (!showPreview.value) return;
  if (event.key === 'ArrowLeft' && event.ctrlKey) {
    // Ctrl + ← ：向前翻页
    event.preventDefault();
    changePreviewPage(-1);
  } else if (event.key === 'ArrowRight' && event.ctrlKey) {
    // Ctrl + → ：向后翻页
    event.preventDefault();
    changePreviewPage(1);
  } else if (event.key === 'Escape') {
    // Esc：退出预览
    event.preventDefault();
    closePreview();
  }
};

const getFilenameFromDisposition = (disposition = '') => {
  if (!disposition) return '';
  // 优先解析 RFC 5987 格式 filename*=UTF-8''
  const utf8Match = disposition.match(/filename\*\s*=\s*UTF-8''([^;]+)/i);
  if (utf8Match && utf8Match[1]) {
    try {
      return decodeURIComponent(utf8Match[1]);
    } catch (e) {
      return utf8Match[1];
    }
  }

  const asciiMatch = disposition.match(/filename\s*=\s*"?([^";]+)"?/i);
  if (asciiMatch && asciiMatch[1]) {
    return decodeURIComponent(asciiMatch[1]);
  }
  return '';
};

const resolveDownloadFilename = (headers, fallbackName, fileId) => {
  if (headers) {
    const headerValue = headers['content-disposition'] || headers['Content-Disposition'];
    const headerFilename = getFilenameFromDisposition(headerValue);
    if (headerFilename) {
      return headerFilename;
    }
  }
  if (fallbackName) {
    return fallbackName;
  }
  return `file_${fileId || 'download'}.xlsx`;
};

/** 下载按钮处理：调用接口后创建 Blob 触发浏览器下载 */
const downloadFile = async (file) => {
  const fileId = typeof file === 'object' ? file?.fileId : file;
  const fallbackName = typeof file === 'object' ? file?.fileName : '';
  if (!fileId) {
    showMessage('无法识别要下载的文件', 'error');
    return;
  }
  try {
    const res = await downloadFileApi(fileId);
    const blob = new Blob([res.data]);
    const url = window.URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = resolveDownloadFilename(res.headers || {}, fallbackName, fileId);
    link.click();
    window.URL.revokeObjectURL(url);
    showMessage('下载成功', 'success');
  } catch (error) {
    showMessage(error.message || '下载失败', 'error');
  }
};

/** 删除文件并刷新列表（带 confirm） */
const deleteFile = async (fileId) => {
  if (!confirm('确定要删除这个文件吗？')) return;

  try {
    await deleteFileApi({
      fileIds:[fileId]
    });
    showMessage('删除成功', 'success');
    loadFileList();
  } catch (error) {
    showMessage(error.message || '删除失败', 'error');
  }
};

/** 跳转到 AI 助手做分析：携带 fileId */
const analyzeFile = (fileId) => {
  router.push({ path: '/ai', query: { fileId } });
};

/** 将字节数格式化为 KB/MB 等 */
const formatFileSize = (bytes) => {
  if (!bytes) return '0 B';
  const k = 1024;
  const sizes = ['B', 'KB', 'MB', 'GB'];
  const i = Math.floor(Math.log(bytes) / Math.log(k));
  return Math.round(bytes / Math.pow(k, i) * 100) / 100 + ' ' + sizes[i];
};

/** 上传状态显示文本 */
const getUploadStatusName = (status) => {
  const statusMap = {
    0: '处理中',
    1: '成功',
    2: '失败',
  };
  return statusMap[status] || '未知';
};

/** Excel 预览表格单元格格式化 */
const formatCellValue = (value) => {
  if (value === null || value === undefined) return '';
  return String(value);
};

onMounted(() => {
  loadFileList();
  window.addEventListener('keydown', handleKeydown);
});

onBeforeUnmount(() => {
  window.removeEventListener('keydown', handleKeydown);
});
</script>

<style lang="scss" scoped>
/* 根容器：与设计稿保持一致的卡片间距和背景 */
.file-management {
  width: 100%;
  height: 100%;
  border-radius: 10px;
  background: #fff; // paint_2:8513[1] - 设计稿中间区域背景色
  display: flex;
  flex-direction: column;
  gap: 0;
  /* 保持与 AI 助手页面一致：小于一定宽度时通过横向滚动，而不是内部换行挤压布局 */
  min-width: 950px;
}

.file-list-view {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
}

.content-wrapper {
  flex: 1;
  padding: 25px; // 设计稿位置: relativeX:25, relativeY:100
  display: flex;
  flex-direction: column;
  gap: 20px; // 上传按钮和表格之间的间距
  min-height: 0;
  overflow: hidden;
}

/* 搜索区域：参考设计稿样式 */
.search-section {
  width: 100%;
  height: 80px; // 设计稿高度 (容器 45)
  background: transparent; // 设计稿中搜索区域没有单独背景
  border-bottom: 1px solid rgba(0, 0, 0, 0); // paint_2:8619
  box-shadow: 0px 2px 3px 0px rgba(0, 0, 0, 0.04); // effect_2:8621
  padding: 20px; // 设计稿padding: relativeX:20, relativeY:20
  display: flex;
  align-items: center;

  .search-form {
    width: 100%;
    display: flex;
    align-items: center;

    .search-row {
      display: flex;
      align-items: center;
      gap: 20px; // 设计稿间距
      flex-wrap: nowrap;
      min-width: 0;

      .search-item {
        display: flex;
        align-items: center;
        gap: 5px;
        height: 40px; // 设计稿高度

        label {
          font-size: 14px;
          color: #222222; // paint_2:8439
          white-space: nowrap;
          text-align: right;
          width: 74px; // 设计稿label宽度
        }

        input,
        select {
          width: 270px; // 设计稿输入框宽度
          height: 40px; // 设计稿输入框高度
          padding: 0 10px; // 设计稿padding
          border: 1px solid #DCDEE0; // paint_2:9012
          border-radius: 4px;
          background: #ffffff; // paint_2:8531
          font-size: 14px;
          color: #222222; // paint_2:8439
          transition: border-color 0.3s;

          &::placeholder {
            color: #999999; // paint_2:9018
          }

          &:focus {
            outline: none;
            border-color: #4B8AF6; // paint_2:8740
          }
        }

        select {
          width: 216px; // 设计稿下拉框宽度
          -webkit-appearance: none;
          -moz-appearance: none;
          appearance: none;
          background-image: url("data:image/svg+xml,%3Csvg width='8' height='8' viewBox='0 0 8 8' fill='none' xmlns='http://www.w3.org/2000/svg'%3E%3Cpath d='M4 8L0 0H8L4 8Z' fill='%23999'/%3E%3C/svg%3E");
          background-repeat: no-repeat;
          background-position: right 10px center;
          padding-right: 30px;
        }
      }

      .search-actions {
        display: flex;
        gap: 10px; // 设计稿间距
        margin-left: auto;

        .search-btn {
          width: 92px; // 设计稿按钮宽度
          height: 40px; // 设计稿按钮高度
          background: #4B8AF6; // paint_2:8740
          color: #ffffff; // paint_2:9533
          border: 1px solid #4B8AF6; // paint_2:8740
          border-radius: 6px; // 设计稿borderRadius
          cursor: pointer;
          font-size: 14px;
          white-space: nowrap;
          transition: background 0.3s;

          &:hover {
            background: #3b7ae6;
          }
        }

        .reset-btn {
          width: 92px; // 设计稿按钮宽度
          height: 40px; // 设计稿按钮高度
          background: #ffffff; // paint_2:8531
          color: #222222; // paint_2:8439
          border: 1px solid #DCDEE0; // paint_2:9012
          border-radius: 4px;
          cursor: pointer;
          font-size: 14px;
          white-space: nowrap;
          transition: all 0.3s;

          &:hover {
            border-color: #4B8AF6; // paint_2:8740
            color: #4B8AF6; // paint_2:8740
          }
        }
      }
    }
  }
}

/* 上传文件按钮区域 */
.upload-section {
  display: flex;
  align-items: center;
  flex-shrink: 0;

  .upload-btn {
    width: 110px; // 设计稿宽度 (组 14599)
    height: 40px; // 设计稿高度
    background: #4B8AF6; // paint_2:8740
    color: #ffffff; // paint_2:8531
    border: 1px solid #4B8AF6; // paint_2:8740
    border-radius: 6px; // 设计稿borderRadius
    cursor: pointer;
    font-size: 14px;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 6px; // 设计稿间距: 图标和文字之间
    transition: background 0.3s;
    box-shadow: 0px 2px 3px 0px rgba(0, 0, 0, 0.04); // effect_2:8220

    .upload-icon {
      width: 16px;
      height: 16px;
      flex-shrink: 0;
    }

    span {
      white-space: nowrap;
    }

    &:hover {
      background: #3b7ae6;
    }
  }
}

/* 文件表格卡片：与设计稿一致的样式 */
.file-table-container {
  width: 100%; // 设计稿宽度 (蒙版)
  height: fit-content;
  background: #ffffff; // paint_2:8531
  border-radius: 10px; // 设计稿borderRadius
  border: 1px solid rgba(0, 0, 0, 0); // paint_2:9098
  overflow: hidden;
  padding-bottom: 0;
  position: relative;
  display: flex;
  flex-direction: column;
  min-height: 0;
  box-shadow: 0px 0px 10px 0px rgba(0, 0, 0, 0.05); // effect_2:8621 - 设计稿阴影

  .table-wrapper {
    overflow-y: auto; // 允许垂直滚动
    overflow-x: hidden; // 禁止横向滚动
    min-height: 0;
  }

  .file-table {
    width: 100%;
    height: fit-content;
    border-collapse: collapse;
    table-layout: fixed; // 固定表格布局，确保列宽正确
    margin: 0;
    padding: 0 16px;
    display: block;

    thead {
      width: 100%;
      display: block;

      tr {
        width: 100%;
        display: flex;
      }

      th {
        padding: 0;
        height: 36px; // 设计稿表头高度 (组 1863)
        line-height: 36px;
        text-align: left;
        font-weight: 400;
        font-size: 14px;
        color: #9CA3AF; // paint_2:9414
        border: none;
        vertical-align: middle;
        padding-right: 0;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;

        &:first-child {
          width: 50px; // 设计稿序号列宽度，固定50px
          min-width: 50px;
          max-width: 50px;
        }

        &:nth-child(2) {
          // 文件名称列：根据设计稿比例，使用百分比确保响应式
          flex: 1;
          min-width: 200px;
        }

        &:nth-child(3) {
          min-width: 120px;
          text-align: center;
        }

        &:nth-child(4) {
          // 文件类型列：192/1455 ≈ 13.2%
          min-width: 90px;
        }

        &:nth-child(5) {
          // 上传状态列：232/1455 ≈ 15.9%
          min-width: 90px;
        }

        &:last-child {
          // 操作列：剩余空间
          width: 320px;
          padding-right: 25px; // 右侧padding
        }
      }
    }

    tbody {
      width: 100%;
      display: block;

      tr {
        width: 100%;
        display: flex;
        border-bottom: 1px solid #E5E7EB; // paint_2:8923
        height: 50px; // 设计稿行高度 (组 14576, 组 14577等)

        &:hover {
          background: rgba(0, 0, 0, 0.02);
        }

        &:last-child {
          border-bottom: none;
        }

        td {
          padding: 12px 0; // 设计稿padding: 12px 0px (组 14574)
          font-size: 14px;
          color: #222222; // paint_2:8439
          vertical-align: middle;
          padding-right: 0;
          overflow: hidden;
          text-overflow: ellipsis;
          white-space: nowrap;

          &.text-center {
            text-align: center;
            color: #999;
            padding: 40px 16px;
            white-space: normal;
          }

          &:first-child {
            width: 50px; // 固定50px，与表头保持一致
            min-width: 50px;
            max-width: 50px;
          }

          &:nth-child(2) {
            // 文件名称列：与表头保持一致
            flex: 1;
            min-width: 200px;
          }

          &:nth-child(3) {
            // 文件大小列：与表头保持一致
            min-width: 120px;
            text-align: center;
          }

          &:nth-child(4) {
            // 文件类型列：与表头保持一致
            min-width: 90px;
          }

          &:nth-child(5) {
            // 上传状态列：与表头保持一致
            min-width: 90px;
          }

          &:last-child {
            // 操作列：与表头保持一致，使用剩余空间
            width: 320px;
            padding-right: 25px; // 右侧padding，与表头保持一致
            white-space: normal; // 操作按钮允许换行
          }
        }
      }
    }
  }

  .pagination-container {
    padding-right: 25px;
  }
}

/* 表格内单元格样式 */
.file-index-cell {
  text-align: left;
  color: #222222; // paint_2:8439
}

.file-name-cell {
  padding-left: 0 !important;
  color: #222222; // paint_2:8439
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 100%;
}

.file-size-cell {
  padding-left: 0 !important;
  color: #222222; // paint_2:8439
  font-family: monospace;
}

.file-type-cell {
  padding-left: 0 !important;
  color: #222222; // paint_2:8439
}

.file-status-cell {
  padding: 1px 9px; // 设计稿padding
  border-radius: 4px;
  font-size: 12px;
  display: inline-block;
  border: 1px solid rgba(0, 0, 0, 0); // paint_2:9098

  &.file-status-0 {
    background: rgba(75, 138, 246, 0.06); // paint_2:9318
    color: #4B8AF6; // paint_2:9325
  }

  &.file-status-1 {
    background: rgba(4, 203, 147, 0.06); // paint_2:9169
    color: #04CB93; // paint_2:9176
  }

  &.file-status-2 {
    background: rgba(254, 87, 59, 0.08); // paint_2:9095
    color: #FE573B; // paint_2:9091
  }
}

.file-actions-cell {
  display: flex;
  gap: 15px; // 设计稿间距 (flexContainerInfo gap)
  padding-left: 0;
  width: 320px; // 设计稿宽度

  .file-action-btn {
    height: 26px; // 设计稿按钮高度 (容器 14136等)
    padding: 3px 12px; // 设计稿padding
    border: 1px solid;
    background: transparent;
    border-radius: 4px;
    cursor: pointer;
    font-size: 12px;
    transition: all 0.3s;
    white-space: nowrap;
    display: flex;
    align-items: center;
    justify-content: center;

    &.preview-btn {
      width: 52px; // 设计稿宽度 (容器 14136)
    }

    &.ai-btn {
      width: 63px; // 设计稿宽度 (容器 14139)
    }

    &.download-btn {
      width: 52px; // 设计稿宽度 (容器 14137)
    }

    &.delete-btn {
      width: 52px; // 设计稿宽度 (容器 14140)
    }

    &.preview-btn,
    &.ai-btn,
    &.download-btn {
      border-color: #4B8AF6; // paint_2:8740
      color: #4B8AF6; // paint_2:8548

      &:hover {
        background: rgba(75, 138, 246, 0.1);
      }
    }

    &.delete-btn {
      border-color: #FE573B; // paint_2:9062
      color: #FE573B; // paint_2:9062

      &:hover {
        background: rgba(254, 87, 59, 0.1);
      }
    }
  }
}

/* 上传文件模态框样式：与设计稿保持一致 */
.modal-overlay {
  position: fixed;
  inset: 0;
  background: rgba(9, 16, 29, 0.45);
  backdrop-filter: blur(4px);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
  z-index: 1000;
}

.modal-content {
  width: min(520px, 100%);
  max-height: 85vh;
  background: linear-gradient(145deg, #ffffff 0%, #f6f8ff 100%);
  border: 1px solid rgba(76, 132, 255, 0.12);
  border-radius: 20px;
  box-shadow: 0 25px 80px rgba(15, 23, 42, 0.25);
  overflow: hidden;
  display: flex;
  flex-direction: column;
  animation: modal-pop 0.3s ease;

  .modal-header {
    padding: 20px 28px;
    border-bottom: 1px solid rgba(99, 102, 241, 0.15);
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: 12px;

    h3 {
      margin: 0;
      font-size: 18px;
      color: #1d2b53;
      font-weight: 600;
    }

    .close-btn {
      width: 32px;
      height: 32px;
      border-radius: 50%;
      border: none;
      background: rgba(99, 102, 241, 0.08);
      color: #6065d5;
      font-size: 18px;
      cursor: pointer;
      transition: all 0.2s;

      &:hover {
        background: rgba(99, 102, 241, 0.2);
      }
    }
  }

  .modal-body {
    padding: 28px;
    display: flex;
    flex-direction: column;
    gap: 20px;

    input[type='file'] {
      width: 100%;
      padding: 22px 18px;
      border: 1px dashed rgba(99, 102, 241, 0.5);
      border-radius: 16px;
      background: rgba(99, 102, 241, 0.04);
      color: #4b4f8d;
      cursor: pointer;
      transition: all 0.2s;
      font-size: 14px;

      &::file-selector-button {
        margin-right: 16px;
        border: none;
        background: #4b8af6;
        color: #fff;
        padding: 10px 16px;
        border-radius: 12px;
        cursor: pointer;
        transition: background 0.2s;
      }

      &:hover {
        border-color: #4b8af6;
        background: rgba(75, 138, 246, 0.08);
      }
    }

    .upload-progress {
      display: flex;
      flex-direction: column;
      gap: 16px;

      .upload-item {
        padding: 14px 16px;
        background: #fff;
        border-radius: 14px;
        border: 1px solid rgba(99, 102, 241, 0.12);
        box-shadow: 0 8px 24px rgba(15, 23, 42, 0.06);
        font-size: 14px;
        color: #374151;

        .progress-bar {
          width: 100%;
          height: 8px;
          background: #eef2ff;
          border-radius: 999px;
          margin-top: 10px;
          overflow: hidden;

          .progress-fill {
            height: 100%;
            background: linear-gradient(90deg, #4b8af6, #67c3f3);
            transition: width 0.3s ease;
          }
        }
      }
    }
  }
}

@keyframes modal-pop {
  from {
    opacity: 0;
    transform: translateY(10px) scale(0.96);
  }

  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}

/* 预览视图样式 */
.file-preview-view {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  background: #F7FAFF; // paint_2:8513[0]
  border-radius: 10px;
  overflow: hidden;

  .preview-view-content {
    flex: 1;
    padding: 16px;
    overflow: auto;
    display: flex;
    flex-direction: column;
    min-height: 0;
  }
}

/* Excel预览容器样式 */
.excel-preview-container {
  width: 100%;
  height: 100%;
  background: #ffffff; // paint_2:8513[1]
  border-radius: 10px;
  box-shadow: 0px 0px 10px 0px rgba(0, 0, 0, 0.05); // effect_2:8621
  display: flex;
  flex-direction: column;
  overflow: hidden;
  position: relative;

  .preview-toolbar {
    width: 100%;
    padding: 20px;
    border-bottom: 1px solid #e5edff;
    background: #f9fbff;
    display: flex;
    justify-content: space-between;
    align-items: flex-start;
    gap: 20px;
    flex-shrink: 0;

    .toolbar-info {
      display: flex;
      flex-direction: column;
      gap: 6px;

      .toolbar-label {
        font-size: 13px;
        color: #8c9ac7;
        margin: 0;
      }

      .toolbar-title {
        font-size: 18px;
        color: #1d39c4;
        margin: 0;
        font-weight: 600;
      }

      .toolbar-meta {
        font-size: 13px;
        color: #6b7280;

        span {
          margin-left: 6px;
        }
      }
    }

    .toolbar-actions {
      display: flex;
      gap: 10px;
      align-items: center;
      flex-wrap: wrap;
    }
  }

  .ghost-btn {
    height: 32px;
    padding: 0 16px;
    border-radius: 6px;
    border: 1px solid #cdd5f5;
    background: #fff;
    color: #4b65f1;
    font-size: 14px;
    cursor: pointer;
    transition: all 0.2s;

    &:hover:not(:disabled) {
      background: #eff3ff;
      border-color: #4b65f1;
    }

    &:disabled {
      opacity: 0.5;
      cursor: not-allowed;
    }

    &.primary {
      background: #4b8af6;
      border-color: #4b8af6;
      color: #fff;

      &:hover:not(:disabled) {
        background: #3774e1;
      }
    }

    &.icon-btn {
      padding: 0 10px;
      font-size: 18px;
      line-height: 1;
    }
  }

  .preview-table-card {
    flex: 1;
    margin: 16px 20px;
    background: #fff;
    border: 1px solid #e5e7eb;
    border-radius: 14px;
    display: flex;
    flex-direction: column;
    overflow: hidden;
    box-shadow: 0 8px 24px rgba(15, 23, 42, 0.05);
    min-height: 0;

    .table-card-header {
      padding: 16px 20px;
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 16px;
      background: #fff;
      flex-wrap: wrap;

      .table-card-title {
        display: flex;
        flex-direction: column;
        gap: 4px;

        span:first-child {
          font-size: 16px;
          font-weight: 600;
          color: #1d39c4;
        }

        .table-card-meta {
          font-size: 12px;
          color: #8b98b8;
        }
      }
    }

    .preview-table-wrapper {
      flex: 1;
      padding: 0 20px 20px;
      overflow-x: auto;
      overflow-y: auto;
      min-height: 0;
    }
  }

  .preview-table.enhanced-table {
    width: 100%;
    min-width: max-content;
    border-collapse: separate;
    border-spacing: 0;
    font-size: 13px;
    color: #1f2937;
    background: #fff;

    thead th {
      background: #f0f5ff;
      color: #1d39c4;
      font-weight: 700;
      padding: 12px 16px;
      border-bottom: 1px solid #dbeafe;
      position: sticky;
      top: 0;
      z-index: 1;
      text-align: center;
      white-space: nowrap;

      &:first-child {
        text-align: left;
      }
    }

    tbody tr {
      transition: background 0.2s;

      &:nth-child(odd) {
        background: #f8fbff;
      }

      &:nth-child(even) {
        background: #fff;
      }

      &:hover {
        background: #eef5ff;
      }
    }

    td {
      padding: 12px 16px;
      border-bottom: 1px solid #eef2ff;
      text-align: left;
      color: #374151;
      white-space: nowrap;
      font-weight: 400;

      &:first-child {
        color: #1f2937;
        font-weight: 500;
      }
    }

    .empty-data {
      text-align: center;
      padding: 40px 16px;
      color: #9ca3af;
      font-style: italic;
    }
  }

  .preview-footer {
    margin: 0 20px 20px;
    padding: 16px 20px;
    border: 1px solid #e5e7eb;
    border-radius: 12px;
    background: #fff;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
    flex-wrap: wrap;
  }

  .sheet-pill-group {
    display: flex;
    gap: 8px;
    flex-wrap: wrap;

    .sheet-pill {
      padding: 6px 16px;
      border-radius: 18px;
      border: 1px solid #d7def5;
      background: #f5f7ff;
      color: #4b8af6;
      font-size: 13px;
      cursor: pointer;
      transition: all 0.2s;

      &:hover {
        border-color: #4b8af6;
      }

      &.active {
        background: #4b8af6;
        border-color: #4b8af6;
        color: #fff;
      }
    }
  }

  /* 加载提示 */
  .loading-overlay {
    position: absolute;
    inset: 0;
    background: rgba(255, 255, 255, 0.9);
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 16px;
    z-index: 100;

    .loading-spinner {
      width: 40px;
      height: 40px;
      border: 4px solid #E5E7EB; // paint_2:8923
      border-top-color: #4B8AF6; // paint_2:8740
      border-radius: 50%;
      animation: spin 1s linear infinite;
    }

    .loading-text {
      font-size: 14px;
      color: #606266; // paint_2:11323
    }
  }

  @keyframes spin {
    to {
      transform: rotate(360deg);
    }
  }

  /* 错误提示 */
  .error-overlay {
    position: absolute;
    inset: 0;
    background: rgba(255, 255, 255, 0.95);
    display: flex;
    align-items: center;
    justify-content: center;
    z-index: 100;

    .error-content {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 16px;
      padding: 24px;
      background: #ffffff;
      border-radius: 8px;
      box-shadow: 0px 4px 12px rgba(0, 0, 0, 0.1);

      .error-icon {
        font-size: 48px;
      }

      .error-message {
        font-size: 14px;
        color: #FE573B; // paint_2:9091
        text-align: center;
        max-width: 400px;
      }

      .retry-btn {
        height: 32px;
        padding: 0 16px;
        background: #4B8AF6; // paint_2:8740
        border: 1px solid #4B8AF6; // paint_2:8740
        border-radius: 4px;
        cursor: pointer;
        font-size: 14px;
        color: #ffffff; // paint_2:8531
        transition: background 0.3s;

        &:hover {
          background: #3b7ae6;
        }
      }
    }
  }
}
</style>
