/**
 * v-panel-resize
 * 在左右面板之间拖拽调整宽度
 *
 * 用法：
 * <div class="panel-resize-handle" v-panel-resize="{ minLeftWidth: 640, minRightWidth: 320, maxRightWidth: 520 }"></div>
 */
const setupResize = (el, binding = {}) => {
    // ---------- 通用清理：移除之前绑定的事件 ----------
    const cleanup = () => {
        if (!el.__panelResizeState__) return;
        const { onMouseDown, onMouseMove, onMouseUp } = el.__panelResizeState__;
        document.body.classList.remove('resizing-panel');
        document.removeEventListener('mousemove', onMouseMove);
        document.removeEventListener('mouseup', onMouseUp);
        el.removeEventListener('mousedown', onMouseDown);
        el.__panelResizeState__ = null;
    };

    cleanup();

    const parent = el.parentElement;
    if (!parent) return;

    // ---------- 查找左右面板（支持自定义选择器） ----------
    const leftPanel =
        binding.value?.leftSelector
            ? parent.querySelector(binding.value.leftSelector)
            : el.previousElementSibling;
    const rightPanel =
        binding.value?.rightSelector
            ? parent.querySelector(binding.value.rightSelector)
            : el.nextElementSibling;

    if (!leftPanel || !rightPanel) return;

    // ---------- 合并配置：默认值 + 绑定值 ----------
    const options = {
        minLeftWidth: 620,
        minRightWidth: 320,
        maxRightWidth: 520,
        handleWidth: el.getBoundingClientRect().width || 12,
        ...binding.value,
    };

    let startX = 0;
    let startRightWidth = 0;
    let containerWidth = 0;
    let isDragging = false;

    // ---------- 拖拽辅助清理 ----------
    const cleanupDraggingState = () => {
        document.body.classList.remove('resizing-panel');
        document.removeEventListener('mousemove', onMouseMove);
        document.removeEventListener('mouseup', onMouseUp);
    };

    // ---------- 鼠标移动：实时计算左右面板宽度 ----------
    const onMouseMove = (event) => {
        if (!isDragging) return;
        const deltaX = event.clientX - startX;
        let newRightWidth = startRightWidth - deltaX;
        const minRightAllowed = options.minRightWidth ?? 300;
        const availableRight = containerWidth - options.minLeftWidth - options.handleWidth;
        let maxRightAllowed = options.maxRightWidth ?? Number.POSITIVE_INFINITY;

        if (Number.isFinite(availableRight)) {
            maxRightAllowed = Math.min(maxRightAllowed, availableRight);
        }

        if (!Number.isFinite(maxRightAllowed)) {
            maxRightAllowed = availableRight;
        }

        if (typeof maxRightAllowed !== 'number' || Number.isNaN(maxRightAllowed)) {
            maxRightAllowed = options.maxRightWidth ?? minRightAllowed;
        }

        maxRightAllowed = Math.max(maxRightAllowed, minRightAllowed);

        if (containerWidth) {
            const leftWidth = containerWidth - newRightWidth - options.handleWidth;
            if (leftWidth < options.minLeftWidth) {
                newRightWidth = containerWidth - options.minLeftWidth - options.handleWidth;
            }
        }

        newRightWidth = Math.min(Math.max(newRightWidth, minRightAllowed), maxRightAllowed);

        rightPanel.style.width = `${newRightWidth}px`;
        rightPanel.style.flex = `0 0 ${newRightWidth}px`;
        leftPanel.style.flex = '1 1 auto';
    };

    // ---------- 鼠标抬起：结束拖拽 ----------
    const onMouseUp = () => {
        if (!isDragging) return;
        isDragging = false;
        cleanupDraggingState();
    };

    // ---------- 鼠标按下：初始化拖拽状态 ----------
    const onMouseDown = (event) => {
        event.preventDefault();
        startX = event.clientX;
        startRightWidth = rightPanel.getBoundingClientRect().width;
        containerWidth = parent.getBoundingClientRect().width;
        isDragging = true;
        document.body.classList.add('resizing-panel');
        document.addEventListener('mousemove', onMouseMove);
        document.addEventListener('mouseup', onMouseUp);
    };

    el.addEventListener('mousedown', onMouseDown);

    el.__panelResizeState__ = { onMouseDown, onMouseMove, onMouseUp };
};

// ---------- 指令导出：生命周期钩子包装 setup ----------
const panelResizeDirective = {
    mounted(el, binding = {}) {
        setupResize(el, binding);
    },
    updated(el, binding = {}) {
        setupResize(el, binding);
    },
    beforeUnmount(el) {
        if (!el.__panelResizeState__) return;
        const { onMouseDown, onMouseMove, onMouseUp } = el.__panelResizeState__;
        document.body.classList.remove('resizing-panel');
        document.removeEventListener('mousemove', onMouseMove);
        document.removeEventListener('mouseup', onMouseUp);
        el.removeEventListener('mousedown', onMouseDown);
        el.__panelResizeState__ = null;
    },
};

export default panelResizeDirective;

