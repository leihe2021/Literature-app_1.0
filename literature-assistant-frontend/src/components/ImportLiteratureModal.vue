<template>
  <el-dialog
    :model-value="modelValue"
    @update:model-value="$emit('update:modelValue', $event)"
    title=""
    width="680px"
    :close-on-click-modal="false"
    class="import-modal"
  >
    <template #header>
      <div class="modal-header">
        <div class="modal-icon">
          <svg viewBox="0 0 48 48" fill="none">
            <rect x="4" y="8" width="40" height="32" rx="4" stroke="currentColor" stroke-width="2.5"/>
            <path d="M16 24l6 6 12-12" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"/>
          </svg>
        </div>
        <div class="modal-title">
          <h2>导入文献</h2>
          <p>支持 PDF、Word、Markdown 格式，单文件不超过 30MB</p>
        </div>
      </div>
    </template>

    <div class="modal-content">
      <!-- 文件上传区域 -->
      <div
        class="upload-zone"
        :class="{ 'is-dragging': isDragging, 'has-file': selectedFile }"
        @dragover.prevent="handleDragOver"
        @dragleave="handleDragLeave"
        @drop.prevent="handleDrop"
        @click="triggerFileInput"
      >
        <input
          type="file"
          ref="fileInputRef"
          hidden
          @change="handleFileSelect"
          accept=".pdf,.doc,.docx,.md,.markdown"
        />

        <template v-if="!selectedFile">
          <div class="upload-icon">
            <svg viewBox="0 0 64 64" fill="none">
              <path d="M32 44V20M24 28l8-8 8 8" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"/>
              <path d="M12 40v8a8 8 0 008 8h24a8 8 0 008-8v-8" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"/>
            </svg>
          </div>
          <div class="upload-text">
            <span class="main">拖拽文件到此处</span>
            <span class="sub">或点击浏览选择文件</span>
          </div>
        </template>

        <template v-else>
          <div class="file-preview">
            <div class="file-icon" :class="selectedFile.extension">
              <span class="extension-label">{{ selectedFile.extension?.toUpperCase() }}</span>
            </div>
            <div class="file-details">
              <span class="file-name">{{ selectedFile.name }}</span>
              <span class="file-size">{{ formatFileSize(selectedFile.size) }}</span>
            </div>
            <button class="remove-btn" @click.stop="removeFile">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <path d="M18 6L6 18M6 6l12 12"/>
              </svg>
            </button>
          </div>
        </template>
      </div>

      <!-- API Key 配置 -->
      <div class="form-section">
        <label class="form-label">
          <svg class="label-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M12 2L2 7l10 5 10-5-10-5zM2 17l10 5 10-5M2 12l10 5 10-5"/>
          </svg>
          MiniMax API Key
        </label>
        <el-input
          v-model="apiKey"
          type="password"
          placeholder="输入 API Key 用于 AI 分析"
          show-password
          clearable
          size="large"
        />
        <p class="form-hint">API Key 将仅用于本次会话的文献分析，不会保存</p>
      </div>

      <!-- 选项 -->
      <div class="form-section" :class="{ 'disabled-section': !hasApiKey }">
        <label class="form-label">
          <svg class="label-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M12 2a10 10 0 100 20 10 10 0 000-20z"/>
            <path d="M12 6v6l4 2"/>
          </svg>
          导入选项
        </label>
        <div class="options-list">
          <el-checkbox v-model="generateGuide" :disabled="!hasApiKey">同时生成 AI 阅读指南</el-checkbox>
          <el-checkbox v-model="extractContent" :disabled="!hasApiKey">自动提取文献内容</el-checkbox>
        </div>
        <p v-if="!hasApiKey" class="options-hint">输入 API Key 后可启用 AI 阅读指南生成</p>
      </div>

      <!-- 实时预览 -->
      <div v-if="isUploading || streamingContent" class="preview-section">
        <div class="preview-header">
          <span class="preview-title">
            <svg class="preview-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M2 3h6a4 4 0 014 4v14a3 3 0 00-3-3H2z"/>
              <path d="M22 3h-6a4 4 0 00-4 4v14a3 3 0 013-3h7z"/>
            </svg>
            {{ previewTitle }}
          </span>
          <span v-if="isUploading" class="streaming-indicator">
            <span class="dot"></span>
            生成中
          </span>
        </div>
        <div class="preview-content" v-html="renderedContent"></div>
      </div>
    </div>

    <template #footer>
      <div class="modal-footer">
        <el-button size="large" @click="handleClose">取消</el-button>
        <el-button
          type="primary"
          size="large"
          :disabled="!canImport || isUploading"
          :loading="isUploading"
          @click="handleImport"
        >
          <svg v-if="!isUploading" class="btn-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M12 5v14M5 12l7 7 7-7"/>
          </svg>
          {{ isUploading ? '导入中...' : '开始导入' }}
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { marked } from 'marked'
import { ElMessage } from 'element-plus'
import { useLiteratureStore } from '@/stores/literatureStore'

const props = defineProps({
  modelValue: Boolean
})

const emit = defineEmits(['update:modelValue', 'success'])

const store = useLiteratureStore()

const fileInputRef = ref(null)
const isDragging = ref(false)
const selectedFile = ref(null)
const apiKey = ref('')
const generateGuide = ref(true)
const extractContent = ref(true)
const isUploading = ref(false)
const streamingContent = ref('')

let eventSource = null

const previewTitle = computed(() => {
  if (streamingContent.value) return '阅读指南预览'
  return '内容预览'
})

const renderedContent = computed(() => {
  if (!streamingContent.value) return ''
  return marked(streamingContent.value)
})

const canImport = computed(() => {
  return selectedFile.value && !isUploading.value
})

const hasApiKey = computed(() => {
  return apiKey.value && apiKey.value.trim().length > 0
})

watch(() => props.modelValue, (newVal) => {
  if (!newVal) {
    resetForm()
  }
})

const handleDragOver = () => {
  isDragging.value = true
}

const handleDragLeave = () => {
  isDragging.value = false
}

const triggerFileInput = () => {
  fileInputRef.value?.click()
}

const handleDrop = (e) => {
  isDragging.value = false
  const files = Array.from(e.dataTransfer.files)
  if (files.length > 0) {
    processFile(files[0])
  }
}

const handleFileSelect = (e) => {
  const files = Array.from(e.target.files)
  if (files.length > 0) {
    processFile(files[0])
  }
}

const processFile = (file) => {
  const validExtensions = ['pdf', 'doc', 'docx', 'md', 'markdown']
  const extension = file.name.split('.').pop().toLowerCase()

  if (!validExtensions.includes(extension)) {
    ElMessage.warning(`不支持的文件类型: ${extension}`)
    return
  }

  const maxSize = 30 * 1024 * 1024
  if (file.size > maxSize) {
    ElMessage.warning('文件超过 30MB 限制')
    return
  }

  selectedFile.value = {
    name: file.name,
    size: file.size,
    extension: extension,
    rawFile: file
  }
}

const removeFile = () => {
  selectedFile.value = null
  if (fileInputRef.value) {
    fileInputRef.value.value = ''
  }
}

const formatFileSize = (bytes) => {
  if (!bytes) return '0 B'
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return `${(bytes / Math.pow(k, i)).toFixed(1)} ${sizes[i]}`
}

const handleImport = async () => {
  if (!canImport.value) return

  isUploading.value = true
  streamingContent.value = ''

  try {
    // 如果有 API Key 且选择了生成指南，使用 SSE 流式预览
    if (hasApiKey.value && generateGuide.value) {
      await uploadWithStreaming()
    } else {
      await uploadSimple()
    }
  } catch (error) {
    if (error.name !== 'AbortError') {
      ElMessage.error('导入失败: ' + error.message)
    }
  } finally {
    isUploading.value = false
  }
}

const uploadSimple = async () => {
  await store.uploadLiterature(selectedFile.value.rawFile, apiKey.value)
  ElMessage.success('文献导入成功')
  emit('success')
}

const uploadWithStreaming = async () => {
  // 先上传文件获取 literatureId
  const result = await store.uploadLiterature(selectedFile.value.rawFile, apiKey.value)

  // 然后生成指南并流式预览
  return new Promise((resolve, reject) => {
    eventSource = store.generateReadingGuide(
      result.id,
      apiKey.value,
      (content) => {
        streamingContent.value += content
      },
      () => {
        isUploading.value = false
        ElMessage.success('文献导入成功')
        emit('success')
        resolve()
      },
      (error) => {
        isUploading.value = false
        ElMessage.error('生成失败: ' + error)
        reject(error)
      }
    )
  })
}

const handleClose = () => {
  if (eventSource) {
    eventSource.close()
    eventSource = null
  }
  emit('update:modelValue', false)
}

const resetForm = () => {
  selectedFile.value = null
  apiKey.value = ''
  generateGuide.value = true
  extractContent.value = true
  isUploading.value = false
  streamingContent.value = ''
  if (fileInputRef.value) {
    fileInputRef.value.value = ''
  }
}
</script>

<style lang="scss" scoped>
:deep(.import-modal) {
  --el-dialog-border-radius: 16px;

  .el-dialog {
    max-width: 680px;
  }

  .el-dialog__header {
    padding: 0;
    margin-right: 0;
  }

  .el-dialog__body {
    padding: 0;
  }

  .el-dialog__footer {
    padding: 0;
  }
}

.modal-header {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
  padding: var(--spacing-lg) var(--spacing-xl);
  border-bottom: 1px solid var(--color-border-light);

  .modal-icon {
    width: 48px;
    height: 48px;
    display: flex;
    align-items: center;
    justify-content: center;
    background: linear-gradient(135deg, var(--color-accent), var(--color-accent-light));
    border-radius: var(--radius-md);
    flex-shrink: 0;

    svg {
      width: 28px;
      height: 28px;
      color: white;
    }
  }

  .modal-title {
    h2 {
      font-family: var(--font-display);
      font-size: 1.25rem;
      font-weight: 600;
      color: var(--color-text-primary);
      margin-bottom: 2px;
    }

    p {
      font-size: 0.8125rem;
      color: var(--color-text-muted);
    }
  }
}

.modal-content {
  padding: var(--spacing-lg) var(--spacing-xl);
}

// 上传区域
.upload-zone {
  border: 2px dashed var(--color-border);
  border-radius: var(--radius-lg);
  padding: var(--spacing-xl);
  text-align: center;
  transition: all var(--transition-normal);
  cursor: pointer;
  background: var(--color-bg-primary);
  margin-bottom: var(--spacing-lg);

  &:hover, &.is-dragging {
    border-color: var(--color-accent);
    background: rgba(30, 58, 95, 0.02);
  }

  &.has-file {
    padding: var(--spacing-md);
    cursor: default;
    border-style: solid;
    border-color: var(--color-accent);
    background: rgba(30, 58, 95, 0.03);
  }

  .upload-icon {
    margin-bottom: var(--spacing-md);

    svg {
      width: 48px;
      height: 48px;
      color: var(--color-accent);
      opacity: 0.7;
    }
  }

  .upload-text {
    .main {
      display: block;
      font-size: 0.9375rem;
      font-weight: 500;
      color: var(--color-text-primary);
      margin-bottom: var(--spacing-xs);
    }

    .sub {
      font-size: 0.8125rem;
      color: var(--color-text-muted);
    }
  }

  .file-preview {
    display: flex;
    align-items: center;
    gap: var(--spacing-md);

    .file-icon {
      width: 48px;
      height: 48px;
      display: flex;
      align-items: center;
      justify-content: center;
      border-radius: var(--radius-md);
      flex-shrink: 0;

      .extension-label {
        font-size: 0.625rem;
        font-weight: 700;
        letter-spacing: 0.05em;
      }

      &.pdf {
        background: linear-gradient(135deg, rgba(220, 53, 69, 0.15), rgba(220, 53, 69, 0.05));
        color: #DC3545;
      }

      &.doc, &.docx {
        background: linear-gradient(135deg, rgba(0, 123, 255, 0.15), rgba(0, 123, 255, 0.05));
        color: #007BFF;
      }

      &.md {
        background: linear-gradient(135deg, rgba(40, 167, 69, 0.15), rgba(40, 167, 69, 0.05));
        color: #28A745;
      }
    }

    .file-details {
      flex: 1;
      text-align: left;
      min-width: 0;

      .file-name {
        display: block;
        font-size: 0.9375rem;
        font-weight: 500;
        color: var(--color-text-primary);
        white-space: nowrap;
        overflow: hidden;
        text-overflow: ellipsis;
      }

      .file-size {
        font-size: 0.8125rem;
        color: var(--color-text-muted);
      }
    }

    .remove-btn {
      width: 32px;
      height: 32px;
      display: flex;
      align-items: center;
      justify-content: center;
      border: none;
      background: var(--color-bg-secondary);
      border-radius: 50%;
      cursor: pointer;
      transition: all var(--transition-fast);

      svg {
        width: 16px;
        height: 16px;
        color: var(--color-text-muted);
      }

      &:hover {
        background: var(--color-error);

        svg {
          color: white;
        }
      }
    }
  }
}

// 表单区块
.form-section {
  margin-bottom: var(--spacing-lg);

  .form-label {
    display: flex;
    align-items: center;
    gap: var(--spacing-sm);
    font-size: 0.875rem;
    font-weight: 500;
    color: var(--color-text-secondary);
    margin-bottom: var(--spacing-sm);

    .label-icon {
      width: 16px;
      height: 16px;
      opacity: 0.7;
    }
  }

  :deep(.el-input__wrapper) {
    border-radius: var(--radius-md);
    box-shadow: none;
    border: 1px solid var(--color-border);
    padding: 8px 16px;

    &:hover, &.is-focus {
      border-color: var(--color-accent);
    }
  }

  .form-hint {
    font-size: 0.75rem;
    color: var(--color-text-muted);
    margin-top: var(--spacing-xs);
  }

  .options-list {
    display: flex;
    flex-direction: column;
    gap: var(--spacing-sm);

    :deep(.el-checkbox__label) {
      font-size: 0.875rem;
      color: var(--color-text-primary);
    }
  }
}

.disabled-section {
  opacity: 0.5;
  pointer-events: none;

  .options-hint {
    font-size: 0.75rem;
    color: var(--color-text-muted);
    margin-top: var(--spacing-xs);
  }
}

// 预览区块
.preview-section {
  background: var(--color-bg-secondary);
  border-radius: var(--radius-md);
  overflow: hidden;

  .preview-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: var(--spacing-sm) var(--spacing-md);
    background: rgba(30, 58, 95, 0.05);
    border-bottom: 1px solid var(--color-border-light);

    .preview-title {
      display: flex;
      align-items: center;
      gap: var(--spacing-xs);
      font-size: 0.8125rem;
      font-weight: 500;
      color: var(--color-text-secondary);

      .preview-icon {
        width: 14px;
        height: 14px;
      }
    }

    .streaming-indicator {
      display: flex;
      align-items: center;
      gap: 6px;
      font-size: 0.75rem;
      color: var(--color-accent);

      .dot {
        width: 6px;
        height: 6px;
        background: var(--color-accent);
        border-radius: 50%;
        animation: pulse 1s infinite;
      }
    }
  }

  .preview-content {
    max-height: 200px;
    overflow-y: auto;
    padding: var(--spacing-md);
    font-size: 0.8125rem;
    line-height: 1.7;
    color: var(--color-text-secondary);

    :deep(h1), :deep(h2), :deep(h3) {
      font-family: var(--font-display);
      font-size: 1rem;
      margin: 0.8em 0 0.4em;
    }

    :deep(p) {
      margin-bottom: 0.5em;
    }

    :deep(ul), :deep(ol) {
      margin-left: 1.2em;
      margin-bottom: 0.5em;
    }
  }
}

.modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: var(--spacing-sm);
  padding: var(--spacing-md) var(--spacing-xl);
  border-top: 1px solid var(--color-border-light);
  background: var(--color-bg-secondary);

  :deep(.el-button--primary) {
    background: var(--color-accent);
    border-color: var(--color-accent);
    padding: 10px 24px;

    &:hover:not(:disabled) {
      background: var(--color-accent-hover);
      border-color: var(--color-accent-hover);
    }

    &:disabled {
      background: var(--color-border);
      border-color: var(--color-border);
    }
  }

  .btn-icon {
    width: 16px;
    height: 16px;
    margin-right: var(--spacing-xs);
  }
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.4; }
}
</style>