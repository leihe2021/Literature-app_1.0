<template>
  <div class="upload-view">
    <div class="upload-header">
      <h1>
        <el-icon><Upload /></el-icon>
        上传文献
      </h1>
      <p class="subtitle">支持 PDF、Word、Markdown 格式，单文件不超过 30MB</p>
    </div>

    <div class="upload-content">
      <!-- 拖拽上传区域 -->
      <div
        class="upload-zone"
        :class="{ 'is-dragging': isDragging }"
        @dragover.prevent="handleDragOver"
        @dragleave="handleDragLeave"
        @drop.prevent="handleDrop"
      >
        <div class="upload-icon">
          <el-icon><Upload /></el-icon>
        </div>
        <div class="upload-text">
          <span class="main-text">拖拽文件到此处，或 <label class="browse-btn">浏览<input type="file" hidden @change="handleFileSelect" accept=".pdf,.doc,.docx,.md,.markdown" /></label></span>
          <span class="hint-text">支持多文件同时上传</span>
        </div>
      </div>

      <!-- 文件列表 -->
      <div v-if="fileList.length > 0" class="file-list">
        <div class="list-header">
          <span>待上传文件 ({{ fileList.length }})</span>
          <el-button text @click="clearFileList">清空</el-button>
        </div>
        <div class="file-items">
          <div v-for="(file, index) in fileList" :key="index" class="file-item">
            <div class="file-icon">
              <el-icon><Document /></el-icon>
            </div>
            <div class="file-info">
              <div class="file-name">{{ file.name }}</div>
              <div class="file-size">{{ formatFileSize(file.size) }}</div>
            </div>
            <div class="file-actions">
              <el-button text circle @click="removeFile(index)">
                <el-icon><Close /></el-icon>
              </el-button>
            </div>
          </div>
        </div>
      </div>

      <!-- API Key 配置 -->
      <div class="api-key-section">
        <h3>
          <el-icon><Key /></el-icon>
          MiniMax API Key
        </h3>
        <p class="api-hint">用于 AI 文档分析与阅读指南生成</p>
        <el-input
          v-model="apiKey"
          type="password"
          placeholder="请输入 API Key"
          show-password
          clearable
        />
      </div>

      <!-- 上传按钮 -->
      <div class="upload-actions">
        <el-button
          type="primary"
          size="large"
          :disabled="fileList.length === 0 || !apiKey || uploading"
          :loading="uploading"
          @click="handleUpload"
        >
          <el-icon v-if="!uploading"><Upload /></el-icon>
          {{ uploading ? '上传中...' : '开始上传' }}
        </el-button>
      </div>
    </div>

    <!-- 上传进度对话框 -->
    <el-dialog
      v-model="showProgressDialog"
      title="上传文献"
      width="700px"
      :close-on-click-modal="false"
    >
      <div class="upload-progress">
        <el-progress
          :percentage="progressPercent"
          :status="progressStatus"
          :indeterminate="uploadMode === 'batch'"
        />
        <div class="progress-text">{{ progressText }}</div>

        <div v-if="uploadMode === 'batch'" class="batch-progress">
          <div class="batch-info">
            <span>正在处理: {{ currentFileIndex + 1 }} / {{ totalFiles }}</span>
            <span v-if="currentFileName">当前文件: {{ currentFileName }}</span>
          </div>
          <div class="batch-files">
            <div
              v-for="(file, index) in uploadResults"
              :key="index"
              class="batch-file"
              :class="file.status"
            >
              <el-icon v-if="file.status === 'success'"><CircleCheck /></el-icon>
              <el-icon v-else-if="file.status === 'error'"><CircleClose /></el-icon>
              <el-icon v-else><Loading /></el-icon>
              <span class="file-name">{{ file.name }}</span>
            </div>
          </div>
        </div>
      </div>
      <template #footer>
        <el-button @click="cancelUpload" :disabled="!uploading">取消</el-button>
        <el-button type="primary" @click="viewResults" :disabled="uploading">
          查看结果
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Upload, Document, Close, Key, CircleCheck, CircleClose, Loading } from '@element-plus/icons-vue'
import { useLiteratureStore } from '@/stores/literatureStore'

const router = useRouter()
const store = useLiteratureStore()

const isDragging = ref(false)
const fileList = ref([])
const apiKey = ref('')
const uploading = ref(false)
const showProgressDialog = ref(false)
const progressPercent = ref(0)
const progressStatus = ref('')
const progressText = ref('')
const uploadMode = ref('single')
const currentFileIndex = ref(0)
const totalFiles = ref(0)
const currentFileName = ref('')
const uploadResults = ref([])

let uploadController = null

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
  const maxSize = 30 * 1024 * 1024 // 30MB

  files.forEach(file => {
    const extension = file.name.split('.').pop().toLowerCase()
    if (!validExtensions.includes(extension)) {
      ElMessage.warning(`不支持的文件类型: ${file.name}`)
      return
    }
    if (file.size > maxSize) {
      ElMessage.warning(`文件超过30MB限制: ${file.name}`)
      return
    }
    if (!fileList.value.find(f => f.name === file.name)) {
      fileList.value.push(file)
    }
  })
}

const removeFile = (index) => {
  fileList.value.splice(index, 1)
}

const clearFileList = () => {
  fileList.value = []
}

const formatFileSize = (bytes) => {
  if (!bytes) return '0 B'
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return `${(bytes / Math.pow(k, i)).toFixed(1)} ${sizes[i]}`
}

const handleUpload = async () => {
  if (fileList.value.length === 0) {
    ElMessage.warning('请选择要上传的文件')
    return
  }

  if (!apiKey.value) {
    ElMessage.warning('请输入 API Key')
    return
  }

  uploadMode.value = fileList.value.length === 1 ? 'single' : 'batch'
  uploading.value = true
  showProgressDialog.value = true
  progressPercent.value = 0
  progressStatus.value = ''
  uploadResults.value = fileList.value.map(f => ({ name: f.name, status: 'pending' }))

  uploadController = new AbortController()

  try {
    if (uploadMode.value === 'single') {
      await uploadSingle()
    } else {
      await uploadBatch()
    }
  } catch (error) {
    if (error.name !== 'AbortError') {
      ElMessage.error('上传失败: ' + error.message)
      progressStatus.value = 'exception'
      progressText.value = '上传失败'
    }
  } finally {
    uploading.value = false
  }
}

const uploadSingle = async () => {
  progressText.value = '正在上传并解析文件...'
  progressPercent.value = 30

  const file = fileList.value[0]
  const result = await store.uploadLiterature(file, apiKey.value)
  progressPercent.value = 100
  progressStatus.value = 'success'
  progressText.value = '上传成功！'
  ElMessage.success('文献上传成功')
}

const uploadBatch = async () => {
  totalFiles.value = fileList.value.length
  currentFileIndex.value = 0
  progressText.value = '正在批量上传...'

  for (let i = 0; i < fileList.value.length; i++) {
    currentFileIndex.value = i
    currentFileName.value = fileList.value[i].name
    uploadResults.value[i].status = 'uploading'

    try {
      await store.uploadLiterature(fileList.value[i], apiKey.value)
      uploadResults.value[i].status = 'success'
      progressPercent.value = Math.round(((i + 1) / totalFiles.value) * 100)
    } catch (error) {
      uploadResults.value[i].status = 'error'
      uploadResults.value[i].error = error.message
      progressPercent.value = Math.round(((i + 1) / totalFiles.value) * 100)
    }
  }

  progressStatus.value = 'success'
  progressText.value = '批量上传完成！'
  ElMessage.success('批量上传完成')
}

const cancelUpload = () => {
  if (uploadController) {
    uploadController.abort()
  }
  uploading.value = false
  showProgressDialog.value = false
  ElMessage.info('已取消上传')
}

const viewResults = () => {
  showProgressDialog.value = false
  router.push('/literature')
}
</script>

<style lang="scss" scoped>
.upload-view {
  max-width: 800px;
  margin: 0 auto;
}

.upload-header {
  margin-bottom: var(--spacing-xl);

  h1 {
    display: flex;
    align-items: center;
    gap: var(--spacing-sm);
    font-family: var(--font-display);
    font-size: 1.75rem;
    color: var(--color-text-primary);
    margin-bottom: var(--spacing-sm);
  }

  .subtitle {
    color: var(--color-text-muted);
    font-size: 0.875rem;
  }
}

.upload-content {
  background: var(--color-bg-card);
  border-radius: var(--radius-lg);
  padding: var(--spacing-xl);
  box-shadow: var(--shadow-card);
  border: 1px solid var(--color-border-light);
}

.upload-zone {
  border: 2px dashed var(--color-border-medium);
  border-radius: var(--radius-lg);
  padding: var(--spacing-2xl);
  text-align: center;
  transition: all 0.3s ease;
  cursor: pointer;

  &:hover, &.is-dragging {
    border-color: var(--color-accent);
    background: rgba(30, 58, 95, 0.03);
  }

  .upload-icon {
    font-size: 3rem;
    color: var(--color-accent);
    margin-bottom: var(--spacing-md);
  }

  .upload-text {
    .main-text {
      font-size: 1rem;
      color: var(--color-text-primary);
    }

    .browse-btn {
      color: var(--color-accent);
      cursor: pointer;
      font-weight: 500;

      &:hover {
        text-decoration: underline;
      }
    }

    .hint-text {
      display: block;
      margin-top: var(--spacing-xs);
      font-size: 0.8125rem;
      color: var(--color-text-muted);
    }
  }
}

.file-list {
  margin-top: var(--spacing-xl);
  border: 1px solid var(--color-border-light);
  border-radius: var(--radius-md);
  overflow: hidden;

  .list-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: var(--spacing-sm) var(--spacing-md);
    background: var(--color-bg-secondary);
    font-size: 0.875rem;
    color: var(--color-text-secondary);
  }

  .file-items {
    max-height: 200px;
    overflow-y: auto;
  }

  .file-item {
    display: flex;
    align-items: center;
    gap: var(--spacing-md);
    padding: var(--spacing-sm) var(--spacing-md);
    border-bottom: 1px solid var(--color-border-light);

    &:last-child {
      border-bottom: none;
    }

    .file-icon {
      font-size: 1.25rem;
      color: var(--color-accent);
    }

    .file-info {
      flex: 1;

      .file-name {
        font-size: 0.875rem;
        color: var(--color-text-primary);
      }

      .file-size {
        font-size: 0.75rem;
        color: var(--color-text-muted);
      }
    }
  }
}

.api-key-section {
  margin-top: var(--spacing-xl);

  h3 {
    display: flex;
    align-items: center;
    gap: var(--spacing-xs);
    font-size: 1rem;
    color: var(--color-text-primary);
    margin-bottom: var(--spacing-xs);
  }

  .api-hint {
    font-size: 0.8125rem;
    color: var(--color-text-muted);
    margin-bottom: var(--spacing-md);
  }
}

.upload-actions {
  margin-top: var(--spacing-xl);
  text-align: center;
}

.upload-progress {
  .progress-text {
    text-align: center;
    margin: var(--spacing-md) 0;
    color: var(--color-text-secondary);
  }

  .batch-progress {
    margin-top: var(--spacing-md);

    .batch-info {
      display: flex;
      justify-content: space-between;
      font-size: 0.8125rem;
      color: var(--color-text-muted);
      margin-bottom: var(--spacing-sm);
    }

    .batch-files {
      max-height: 200px;
      overflow-y: auto;
      padding: var(--spacing-sm);
      background: var(--color-bg-secondary);
      border-radius: var(--radius-md);
    }

    .batch-file {
      display: flex;
      align-items: center;
      gap: var(--spacing-sm);
      padding: var(--spacing-xs) 0;
      font-size: 0.875rem;

      &.success { color: var(--color-success); }
      &.error { color: var(--color-danger); }
      &.uploading { color: var(--color-accent); }

      .file-name {
        flex: 1;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }
    }
  }
}
</style>