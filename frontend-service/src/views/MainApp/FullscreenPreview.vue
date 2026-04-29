<template>
    <div class="fullscreen-preview">
        <!-- 顶部：文件标题 + 关闭按钮 -->
        <div class="fullscreen-header">
            <div class="header-content">
                <h2 class="file-title">{{ fileName || '文件预览' }}</h2>
                <div class="file-meta" v-if="previewData">
                    工作表: {{ currentSheetName }} · 每页 {{ pageSize }} 行
                </div>
            </div>
            <button class="close-btn" @click="closeFullscreen">关闭</button>
        </div>
        <!-- 中间：表格预览/状态提示 -->
        <div class="fullscreen-body" ref="previewBodyRef">
            <div v-if="loading" class="loading-state">
                正在加载Excel数据...
            </div>
            <div v-else-if="error" class="error-state">
                ⚠️ {{ error }}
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
        <!-- 底部：分页与 sheet 切换 -->
        <div class="fullscreen-footer" v-if="previewData">
            <div class="pagination">
                <button class="nav-btn" :disabled="currentPage <= 1" @click="changePage(-1)">
                    上一页
                </button>
                <span class="pagination-info">
                    第 {{ getStartRecord() }}-{{ getEndRecord() }} 行，共 {{ totalRecords }} 行
                </span>
                <button class="nav-btn" :disabled="currentPage >= totalPages" @click="changePage(1)">
                    下一页
                </button>
            </div>
            <div class="sheet-select" v-if="sheets && sheets.length > 1">
                <label for="sheetSelect">工作表</label>
                <el-select id="sheetSelect" v-model="currentSheetIndex" @change="handleSheetChange">
                    <el-option v-for="(sheet, index) in sheets" :key="index"
                        :label="sheet.sheetName || `Sheet${index + 1}`" :value="index">
                    </el-option>
                </el-select>
            </div>
        </div>
    </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed, toRefs } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { previewExcel } from '@/api/file';
import { ElMessage } from 'element-plus';

const route = useRoute();
const router = useRouter();

const fileId = ref(route.query.fileId || '');
const fileName = ref(route.query.fileName || '');
const previewBodyRef = ref(null);
const loading = ref(false);
const error = ref('');
const previewData = ref(null);

// ======== 预览分页状态 ========
const previewState = reactive({
    currentPage: 1,
    pageSize: 20,
    totalPages: 1,
    totalRecords: 0,
    currentSheetIndex: 0,
    sheets: [],
});

const currentSheetName = computed(() => {
    if (previewState.sheets && previewState.sheets.length > 0) {
        const sheet = previewState.sheets[previewState.currentSheetIndex];
        return sheet?.sheetName || `Sheet${previewState.currentSheetIndex + 1}`;
    }
    return 'Sheet1';
});

const { currentPage, pageSize, totalPages, totalRecords, sheets, currentSheetIndex } = toRefs(previewState);

/**
 * 拉取 Excel 预览数据（含分页、sheet 信息）。
 * 步骤：
 * 1. 根据 fileId + 分页参数请求 previewExcel；
 * 2. 写回 headers/dataRows 以及 paginationInfo/sheets；
 * 3. 成功后将滚动条回到顶部，便于阅读。
 */
const loadPreview = async () => {
    if (!fileId.value) {
        error.value = '文件ID不能为空';
        return;
    }

    loading.value = true;
    error.value = '';
    previewData.value = null;

    try {
        const res = await previewExcel(fileId.value, {
            page: previewState.currentPage,
            pageSize: previewState.pageSize,
            sheetIndex: previewState.currentSheetIndex,
        });

        if (res.code === 200) {
            const data = res.data || {};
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

            // 加载完成后滚动到顶部
            if (previewBodyRef.value) {
                setTimeout(() => {
                    previewBodyRef.value.scrollTop = 0;
                }, 100);
            }
        } else {
            error.value = res.message || '加载预览失败';
        }
    } catch (err) {
        error.value = err.message || '加载预览失败，请重试';
    } finally {
        loading.value = false;
    }
};

/** 表格展示的通用 formatter */
const formatCellValue = (value) => {
    if (value === null || value === undefined) return '';
    return String(value);
};

/** 当前页第一条记录 */
const getStartRecord = () => {
    if (previewState.totalRecords === 0) return 0;
    return (previewState.currentPage - 1) * previewState.pageSize + 1;
};

/** 当前页最后一条记录 */
const getEndRecord = () => {
    if (previewState.totalRecords === 0) return 0;
    const end = previewState.currentPage * previewState.pageSize;
    return Math.min(end, previewState.totalRecords);
};

/** 翻页按钮：校验范围后刷新 */
const changePage = (delta) => {
    const newPage = previewState.currentPage + delta;
    if (newPage >= 1 && newPage <= previewState.totalPages) {
        previewState.currentPage = newPage;
        loadPreview();
        // 切换页面后滚动到顶部
        if (previewBodyRef.value) {
            previewBodyRef.value.scrollTop = 0;
        }
    }
};

/** 切换 sheet 时重置页码并刷新 */
const handleSheetChange = () => {
    previewState.currentPage = 1;
    loadPreview();
    // 切换工作表后滚动到顶部
    if (previewBodyRef.value) {
        previewBodyRef.value.scrollTop = 0;
    }
};

/**
 * 关闭窗口（或回退）：
 * - 优先尝试 window.close（新标签页）；
 * - 如果浏览器阻止，fallback 到 router.back。
 */
const closeFullscreen = () => {
    window.close();
    // 如果无法关闭窗口（可能是新标签页），则返回上一页
    setTimeout(() => {
        router.back();
    }, 100);
};

onMounted(() => {
    loadPreview();
});
</script>

<style scoped lang="scss">
.fullscreen-preview {
    width: 100vw;
    height: 100vh;
    display: flex;
    flex-direction: column;
    background: #F9FAFB;
    overflow: hidden;
}

.fullscreen-header {
    padding: 20px 24px;
    background: #ffffff;
    border-bottom: 1px solid #E5E7EB;
    display: flex;
    justify-content: space-between;
    align-items: flex-start;
    flex-shrink: 0;
    box-shadow: 0 1px 3px rgba(0, 0, 0, 0.05);

    .header-content {
        flex: 1;
        min-width: 0;

        .file-title {
            font-size: 18px;
            font-weight: 600;
            color: #1E40AF;
            margin: 0 0 8px 0;
        }

        .file-meta {
            font-size: 13px;
            color: #6B7280;
        }
    }

    .close-btn {
        background: #4B8AF6;
        color: #ffffff;
        border: none;
        border-radius: 6px;
        padding: 8px 16px;
        font-size: 14px;
        cursor: pointer;
        margin-left: 16px;
        transition: background 0.3s;

        &:hover {
            background: #3b7ae6;
        }
    }
}

.fullscreen-body {
    flex: 1;
    overflow: auto;
    padding: 24px;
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

    .loading-state,
    .error-state {
        display: flex;
        align-items: center;
        justify-content: center;
        height: 100%;
        font-size: 14px;
        color: #6B7280;
    }

    .error-state {
        color: #EF4444;
    }

    .preview-table-wrapper {
        width: 100%;
        overflow: auto;
        border-radius: 12px;
        border: 1px solid #E5E7EB;
        background: #ffffff;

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
            border-collapse: separate;
            border-spacing: 0;
            font-size: 14px;
            background: #ffffff;

            thead {
                background: #F0F5FF;
                position: sticky;
                top: 0;
                z-index: 10;

                th {
                    padding: 12px 16px;
                    text-align: center;
                    font-weight: 700;
                    font-size: 14px;
                    color: #1d39c4;
                    border-bottom: 1px solid #DBEAFE;
                    white-space: nowrap;
                    background: #F0F5FF;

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

                    &:nth-child(odd) {
                        background: #F8FBFF;
                    }

                    &:nth-child(even) {
                        background: #FFFFFF;
                    }

                    &:hover {
                        background: #F0F7FF;
                    }

                    td {
                        padding: 12px 16px;
                        white-space: nowrap;
                        font-size: 14px;
                        color: #333333;
                        line-height: 1.5;
                        text-align: right;
                        border-bottom: 1px solid transparent;

                        &:first-child {
                            text-align: left;
                            color: #1F2937;
                            font-weight: 500;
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

.fullscreen-footer {
    padding: 16px 24px;
    background: #ffffff;
    border-top: 1px solid #E5E7EB;
    display: flex;
    justify-content: space-between;
    align-items: center;
    flex-shrink: 0;

    .pagination {
        display: flex;
        align-items: center;
        gap: 12px;

        .nav-btn {
            padding: 6px 12px;
            border: 1px solid #d9d9d9;
            background: white;
            border-radius: 4px;
            cursor: pointer;
            font-size: 12px;
            white-space: nowrap;
            transition: all 0.2s;

            &:hover:not(:disabled) {
                border-color: #4B8AF6;
                color: #4B8AF6;
            }

            &:disabled {
                opacity: 0.5;
                cursor: not-allowed;
            }
        }

        .pagination-info {
            font-size: 12px;
            color: #595959;
            white-space: nowrap;
        }
    }

    .sheet-select {
        display: flex;
        align-items: center;
        gap: 8px;

        label {
            font-size: 12px;
            color: #595959;
            white-space: nowrap;
        }

        :deep(.el-select) {
            min-width: 100px;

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
</style>
