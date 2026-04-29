<template>
  <div class="common-pagination-container" v-if="total > 0">
    <div class="common-pagination">
      <span class="page-info">{{ displayPageInfo }}</span>

      <!-- 页容量下拉 -->
      <select v-if="showPageSizeSelect" class="page-size-select" :value="pageSize" @change="handlePageSizeChange">
        <option v-for="option in pageSizeOptions" :key="option" :value="option">
          {{ option }}条/页
        </option>
      </select>

      <!-- 页码按钮（含省略号） -->
      <div v-if="showPageNumbers && computedTotalPages > 1" class="page-numbers">
        <button class="page-nav-btn" @click="handlePageChange(currentPage - 1)" :disabled="currentPage <= 1">
          ‹
        </button>
        <template v-for="page in visiblePages" :key="page + ''">
          <button v-if="page !== '...'" class="page-number-btn" :class="{ active: page === currentPage }"
            @click="handlePageChange(page)">
            {{ page }}
          </button>
          <span v-else class="page-ellipsis">...</span>
        </template>
        <button class="page-nav-btn" @click="handlePageChange(currentPage + 1)"
          :disabled="currentPage >= computedTotalPages">
          ›
        </button>
      </div>

      <!-- 自定义跳页 -->
      <div v-if="showJump && computedTotalPages > 1" class="page-jump">
        <span>{{ jumpLabel }}</span>
        <input type="number" class="page-input" :min="1" :max="computedTotalPages" v-model.number="jumpValue"
          @keyup.enter="handleJump" />
        <span>页</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue';

// ====== Props & Emits ======
const props = defineProps({
  total: { type: Number, default: 0 },
  currentPage: { type: Number, default: 1 },
  totalPages: { type: Number, default: 1 },
  pageSize: { type: Number, default: 20 },
  pageSizeOptions: {
    type: Array,
    default: () => [10, 20, 50],
  },
  showPageNumbers: { type: Boolean, default: true },
  showPageSizeSelect: { type: Boolean, default: true },
  showJump: { type: Boolean, default: true },
  jumpLabel: { type: String, default: '前往' },
  infoText: { type: String, default: '' },
});

const emit = defineEmits([
  'update:currentPage',
  'update:pageSize',
  'page-change',
  'page-size-change',
  'invalid-jump',
]);

const jumpValue = ref(props.currentPage);

const displayPageInfo = computed(() => {
  if (props.infoText && props.infoText.trim()) {
    return props.infoText;
  }
  return `共 ${props.total} 条`;
});

watch(
  () => props.currentPage,
  (val) => {
    jumpValue.value = val;
  }
);

// 动态计算总页数：优先使用传入 totalPages，否则按 total/pageSize 推导
const computedTotalPages = computed(() => {
  if (props.totalPages && props.totalPages > 0) {
    return props.totalPages;
  }
  return Math.max(1, Math.ceil(props.total / props.pageSize));
});

// 生成带省略号的页码数组：同 History 页面逻辑
const visiblePages = computed(() => {
  const pages = [];
  const total = computedTotalPages.value;
  const current = props.currentPage;

  if (total <= 7) {
    for (let i = 1; i <= total; i += 1) {
      pages.push(i);
    }
  } else if (current <= 4) {
    for (let i = 1; i <= 5; i += 1) {
      pages.push(i);
    }
    pages.push('...');
    pages.push(total);
  } else if (current >= total - 3) {
    pages.push(1);
    pages.push('...');
    for (let i = total - 4; i <= total; i += 1) {
      pages.push(i);
    }
  } else {
    pages.push(1);
    pages.push('...');
    for (let i = current - 1; i <= current + 1; i += 1) {
      pages.push(i);
    }
    pages.push('...');
    pages.push(total);
  }

  return pages;
});

const handlePageChange = (page) => {
  if (page === '...') return;
  if (page < 1 || page > computedTotalPages.value || page === props.currentPage) return;
  // 双向绑定 currentPage，兼容 v-model & 事件回调
  emit('update:currentPage', page);
  emit('page-change', page);
};

// 页容量变化：同步 v-model 并通知父组件
const handlePageSizeChange = (event) => {
  const size = Number(event.target.value);
  if (Number.isNaN(size) || size <= 0) return;
  emit('update:pageSize', size);
  emit('page-size-change', size);
};

// 跳页：合法范围内复用 page-change；超出时触发 invalid-jump
const handleJump = () => {
  const target = Number(jumpValue.value);
  if (Number.isNaN(target)) return;
  if (target >= 1 && target <= computedTotalPages.value) {
    handlePageChange(target);
  } else {
    emit('invalid-jump', { attempted: target, max: computedTotalPages.value });
    jumpValue.value = props.currentPage;
  }
};
</script>

<style scoped lang="scss">
/* 外层容器：统一留出右对齐空间 */
.common-pagination-container {
  width: 100%;
  padding: 16px;
  display: flex;
  justify-content: flex-end;
  box-sizing: border-box;
}

.common-pagination {
  display: flex;
  gap: 16px;
  align-items: center;
  flex-wrap: wrap;
  font-size: 14px;
  color: #606266;

  .page-info {
    white-space: nowrap;
  }

  .page-size-select {
    width: 107px;
    height: 32px;
    padding: 4px 8px;
    padding-right: 30px;
    border: 1px solid #dcdfe6;
    border-radius: 2px;
    background: #fff;
    color: #606266;
    -webkit-appearance: none;
    -moz-appearance: none;
    appearance: none;
    background-image: url("data:image/svg+xml,%3Csvg width='10' height='5' viewBox='0 0 10 5' fill='none' xmlns='http://www.w3.org/2000/svg'%3E%3Cpath d='M0 0L5 5L10 0H0Z' fill='%23999'/%3E%3C/svg%3E");
    background-repeat: no-repeat;
    background-position: right 8px center;
    cursor: pointer;
    transition: border-color 0.3s;

    &:focus {
      outline: none;
      border-color: #4b8af6;
    }
  }

  .page-numbers {
    display: flex;
    align-items: center;
    gap: 4px;

    .page-nav-btn,
    .page-number-btn {
      min-width: 32px;
      height: 32px;
      padding: 0 8px;
      border: 1px solid #dcdfe6;
      background: #fff;
      border-radius: 2px;
      cursor: pointer;
      font-size: 14px;
      color: #606266;
      transition: all 0.3s;
      display: flex;
      align-items: center;
      justify-content: center;

      &:hover:not(:disabled) {
        border-color: #4b8af6;
        color: #4b8af6;
      }

      &:disabled {
        opacity: 0.5;
        cursor: not-allowed;
        background: #f5f5f5;
        color: #ccc;
      }
    }

    .page-number-btn.active {
      background: #4b8af6;
      border-color: #4b8af6;
      color: #fff;
    }

    .page-ellipsis {
      padding: 0 4px;
      color: #606266;
      line-height: 32px;
    }
  }

  .page-jump {
    display: flex;
    align-items: center;
    gap: 8px;

    .page-input {
      width: 56px;
      height: 32px;
      padding: 4px 8px;
      border: 1px solid #dcdfe6;
      border-radius: 2px;
      text-align: center;
      color: #606266;
      background: #fff;
      transition: border-color 0.3s;
      -moz-appearance: textfield;
      appearance: textfield;

      &::-webkit-outer-spin-button,
      &::-webkit-inner-spin-button {
        -webkit-appearance: none;
        appearance: none;
        margin: 0;
      }

      &:focus {
        outline: none;
        border-color: #4b8af6;
      }
    }
  }
}
</style>
