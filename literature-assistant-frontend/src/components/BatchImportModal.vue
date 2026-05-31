<template>
  <el-dialog
    :model-value="modelValue"
    @update:model-value="$emit('update:modelValue', $event)"
    title=""
    width="640px"
    :close-on-click-modal="false"
    class="batch-import-modal"
  >
    <template #header>
      <div class="modal-header">
        <div class="modal-icon">
          <svg viewBox="0 0 48 48" fill="none">
            <rect x="8" y="4" width="32" height="40" rx="4" stroke="currentColor" stroke-width="2.5"/>
            <path d="M16 16h16M16 24h12M16 32h8" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"/>
            <circle cx="36" cy="36" r="10" fill="var(--color-bg-secondary)" stroke="currentColor" stroke-width="2.5"/>
            <path d="M33 36l2.5 2.5 5-5" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"/>
          </svg>
        </div>
        <div class="modal-title">
          <h2>批量导入文献</h2>
          <p>最多同时导入 30 个文件，支持 PDF、Word、Markdown</p>
        </div>
      </div>
    </template>

    <div class="modal-content">
      <!-- 文件上传区域 -->
      <div
        class="upload-zone"
        :class="{ 'is-dragging': isDragging, 'has-files': fileList.length > 0 }"
        @dragover.prevent="handleDragOver"
        @dragleave="handleDragLeave"
        @drop.prevent="handleDrop"
      >
        <input
          type="file"
          ref="fileInputRef"
          hidden
          multiple
          @change="handleFileSelect"
          accept=".pdf,.doc,.docx,.md,.markdown"
        />

        <template v-if="fileList.length === 0">
          <div class="upload-icon">
            <svg viewBox="0 0 64 64" fill="none">
              <rect x="12" y="8" width="40" height="48" rx="4" stroke="currentColor" stroke-width="2.5"/>
              <path d="M20 20h24M20 28h16M20 36h12" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"/>
            </svg>
          </div>
          <div class="upload-text">
            <span class="main">拖拽文件到此处</span>
            <span class="sub">或点击浏览选择多个文件</span>
          </div>
        </template>

        <template v-else>
          <div class="files-summary">
            <span class="files-count">{{ fileList.length }} 个文件</span>
            <el-button text size="small" @click="clearFiles">清空</el-button>
          </div>
        </template>
      </div>

      <!-- 文件列表 -->
      <div v-if="fileList.length > 0" class="file-list">
        <div
          v-for="(file, index) in fileList"
          :key="index"
          class="file-item"
          :class="getFileStatus(file.name)"
        >
          <div class="file-icon" :class="getFileExtension(file.name)">
            <span>{{ getFileExtension(file.name).toUpperCase() }}</span>
          </div>
          <div class="file-info">
            <span class="file-name">{{ file.name }}</span>
            <span class="file-size">{{ formatFileSize(file.size) }}</span>
          </div>
          <div class="file-status">
            <template v-if="getFileStatus(file.name) === 'success'">
              <el-icon class="status-icon success"><CircleCheckFilled /></el-icon>
            </template>
            <template v-else-if="getFileStatus(file.name) === 'error'">
              <el-icon class="status-icon error"><CircleCloseFilled /></el-icon>
            </template>
            <template v-else-if="getFileStatus(file.name) === 'uploading'">
              <el-icon class="status-icon uploading"><Loading /></el-icon>
            </template>
          </div>
        </div>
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
          :disabled="isUploading"
        />
      </div>

      <!-- 总进度条 -->
      <div v-if="isUploading || importComplete" class="progress-section">
        <div class="progress-header">
          <span class="progress-label">{{ progressText }}</span>
          <span class="progress-percent">{{ progressPercent }}%</span>
        </div>
        <el-progress
          :percentage="progressPercent"
          :status="progressStatus"
          :show-text="false"
        />
      </div>
    </div>

    <template #footer>
      <div class="modal-footer">
        <el-button size="large" @click="handleClose" :disabled="isUploading">取消</el-button>
        <el-button
          type="primary"
          size="large"
          :disabled="!canImport || isUploading"
          :loading="isUploading"
          @click="handleImport"
        >
          {{ isUploading ? '导入中...' : '开始导入' }}
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { CircleCheckFilled, CircleCloseFilled, Loading } from '@element-plus/icons-vue'
import { useLiteratureStore } from '@/stores/literatureStore'

const props = defineProps({
  modelValue: Boolean
})

const emit = defineEmits(['update:modelValue', 'success'])

const store = useLiteratureStore()

const fileInputRef = ref(null)
const isDragging = ref(false)
const fileList = ref([])
const apiKey = ref('')
const isUploading = ref(false)
const importComplete = ref(false)
const progressPercent = ref(0)
const progressStatus = ref('')
const progressText = ref('')
const fileResults = ref({}) // { fileName: { status, data, message } }

let uploadController = null

const canImport = computed(() => {
  return fileList.value.length > 0 && apiKey.value && !isUploading.value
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

const handleDrop = (e) => {
  isDragging.value = false
  const files = Array.from(e.dataTransfer.files)
  addFiles(files)
}

const handleFileSelect = (e) => {
  const files = Array.from(e.target.files)
  addFiles(files)
}

const addFiles = (files) => {
  const validExtensions = ['pdf', 'doc', 'docx', 'md', 'markdown']
  const maxSize = 30 * 1024 * 1024

  for (const file of files) {
    const extension = file.name.split('.').pop().toLowerCase()
    if (!validExtensions.includes(extension)) {
      ElMessage.warning(`不支持的文件类型: ${file.name}`)
      continue
    }
    if (file.size > maxSize) {
      ElMessage.warning(`文件超过30MB限制: ${file.name}`)
      continue
    }
    if (!fileList.value.find(f => f.name === file.name)) {
      fileList.value.push(file)
      fileResults.value[file.name] = { status: 'pending' }
    }
  }
}

const clearFiles = () => {
  fileList.value = []
  fileResults.value = {}
  if (fileInputRef.value) {
    fileInputRef.value.value = ''
  }
}

const getFileExtension = (fileName) => {
  return fileName.split('.').pop().toLowerCase()
}

const getFileStatus = (fileName) => {
  return fileResults.value[fileName]?.status || 'pending'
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
  importComplete.value = false
  progressPercent.value = 0
  progressStatus.value = ''
  progressText.value = '正在导入...'

  // 重置所有文件状态为 pending
  for (const file of fileList.value) {
    fileResults.value[file.name] = { status: 'pending' }
  }

  try {
    await new Promise((resolve, reject) => {
      store.batchUploadLiterature(
        fileList.value,
        apiKey.value,
        (progress) => {
          // 总进度回调（如果需要）
        },
        (result) => {
          // 单个文件完成回调
          if (result.status === 'success') {
            fileResults.value[result.fileName] = {
              status: 'success',
              data: result.data
            }
          } else {
            fileResults.value[result.fileName] = {
              status: 'error',
              message: result.message
            }
          }
          // 更新进度
          const completedCount = Object.values(fileResults.value).filter(r => r.status !== 'pending').length
          progressPercent.value = Math.round((completedCount / fileList.value.length) * 100)
        },
        () => {
          // 全部完成
          isUploading.value = false
          importComplete.value = true
          progressPercent.value = 100
          progressStatus.value = 'success'
          progressText.value = '导入完成！'

          const successCount = Object.values(fileResults.value).filter(r => r.status === 'success').length
          const errorCount = Object.values(fileResults.value).filter(r => r.status === 'error').length

          if (errorCount === 0) {
            ElMessage.success(`成功导入 ${successCount} 个文件`)
          } else {
            ElMessage.warning(`导入完成：${successCount} 个成功，${errorCount} 个失败`)
          }
          resolve()
        },
        (error) => {
          // 错误回调
          isUploading.value = false
          progressStatus.value = 'exception'
          progressText.value = '导入失败'
          ElMessage.error('导入失败: ' + error)
          reject(error)
        }
      )
    })
  } catch (error) {
    if (error.name !== 'AbortError') {
      console.error('Import error:', error)
    }
  } finally {
    isUploading.value = false
  }
}

const handleClose = () => {
  if (uploadController) {
    uploadController.abort()
  }
  emit('update:modelValue', false)
}

const resetForm = () => {
  fileList.value = []
  apiKey.value = ''
  isUploading.value = false
  importComplete.value = false
  progressPercent.value = 0
  progressStatus.value = ''
  progressText.value = ''
  fileResults.value = {}
  if (fileInputRef.value) {
    fileInputRef.value.value = ''
  }
}
</script>

<style lang="scss" scoped>
:deep(.batch-import-modal) {
  --el-dialog-border-radius: 16px;

  .el-dialog {
    max-width: 640px;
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
  max-height: 60vh;
  overflow-y: auto;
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

  &.has-files {
    padding: var(--spacing-md);
    cursor: default;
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

  .files-summary {
    display: flex;
    justify-content: space-between;
    align-items: center;

    .files-count {
      font-size: 0.9375rem;
      font-weight: 500;
      color: var(--color-text-primary);
    }
  }
}

// 文件列表
.file-list {
  max-height: 200px;
  overflow-y: auto;
  margin-bottom: var(--spacing-lg);
  border: 1px solid var(--color-border-light);
  border-radius: var(--radius-md);

  .file-item {
    display: flex;
    align-items: center;
    gap: var(--spacing-md);
    padding: var(--spacing-sm) var(--spacing-md);
    border-bottom: 1px solid var(--color-border-light);

    &:last-child {
      border-bottom: none;
    }

    &.success {
      background: rgba(46, 125, 74, 0.05);
    }

    &.error {
      background: rgba(155, 44, 44, 0.05);
    }

    .file-icon {
      width: 36px;
      height: 36px;
      display: flex;
      align-items: center;
      justify-content: center;
      border-radius: var(--radius-sm);
      flex-shrink: 0;

      span {
        font-size: 0.5625rem;
        font-weight: 700;
        letter-spacing: 0.05em;
      }

      &.pdf {
        background: rgba(220, 53, 69, 0.1);
        color: #DC3545;
      }

      &.doc, &.docx {
        background: rgba(0, 123, 255, 0.1);
        color: #007BFF;
      }

      &.md {
        background: rgba(40, 167, 69, 0.1);
        color: #28A745;
      }
    }

    .file-info {
      flex: 1;
      min-width: 0;

      .file-name {
        display: block;
        font-size: 0.875rem;
        color: var(--color-text-primary);
        white-space: nowrap;
        overflow: hidden;
        text-overflow: ellipsis;
      }

      .file-size {
        font-size: 0.75rem;
        color: var(--color-text-muted);
      }
    }

    .file-status {
      .status-icon {
        font-size: 1.125rem;

        &.success {
          color: var(--color-success);
        }

        &.error {
          color: var(--color-error);
        }

        &.uploading {
          color: var(--color-accent);
          animation: rotate 1s linear infinite;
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

    &:hover, &.is-focus {
      border-color: var(--color-accent);
    }
  }
}

// 进度区块
.progress-section {
  background: var(--color-bg-secondary);
  border-radius: var(--radius-md);
  padding: var(--spacing-md);

  .progress-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: var(--spacing-sm);

    .progress-label {
      font-size: 0.875rem;
      font-weight: 500;
      color: var(--color-text-primary);
    }

    .progress-percent {
      font-size: 0.875rem;
      color: var(--color-text-muted);
    }
  }

  :deep(.el-progress-bar__outer) {
    background: var(--color-border-light);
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
}

@keyframes rotate {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}
</style>