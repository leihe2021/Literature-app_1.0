<template>
  <div class="analyze-view">
    <div class="analyze-header">
      <h1>
        <el-icon><DataAnalysis /></el-icon>
        文献分析
      </h1>
      <p class="subtitle">上传本地文献并生成阅读指南</p>
    </div>

    <div class="analyze-content">
      <!-- 模式切换 -->
      <div class="mode-tabs">
        <el-radio-group v-model="mode">
          <el-radio-button value="upload">上传文献</el-radio-button>
          <el-radio-button value="library">从文献库选择</el-radio-button>
        </el-radio-group>
      </div>

      <!-- 上传模式 -->
      <div v-if="mode === 'upload'" class="upload-mode">
        <div
          class="upload-zone"
          :class="{ 'is-dragging': isDragging }"
          @dragover.prevent="handleDragOver"
          @dragleave="handleDragLeave"
          @drop.prevent="handleDrop"
        >
          <div class="upload-icon">
            <el-icon><Document /></el-icon>
          </div>
          <div class="upload-text">
            <span class="main-text">拖拽文献到此处，或 <label class="browse-btn">浏览<input type="file" hidden @change="handleFileSelect" accept=".pdf,.doc,.docx,.md,.markdown" /></label></span>
          </div>
        </div>

        <div v-if="selectedFile" class="selected-file">
          <span class="file-icon"><el-icon><Document /></el-icon></span>
          <span class="file-name">{{ selectedFile.name }}</span>
          <span class="file-size">{{ formatFileSize(selectedFile.size) }}</span>
        </div>
      </div>

      <!-- 文献库模式 -->
      <div v-if="mode === 'library'" class="library-mode">
        <el-select
          v-model="selectedLiteratureId"
          placeholder="请选择文献"
          filterable
          :loading="loadingLiterature"
        >
          <el-option
            v-for="item in literatureList"
            :key="item.id"
            :label="item.originalName"
            :value="item.id"
          />
        </el-select>
      </div>

      <!-- API Key 配置 -->
      <div class="api-key-section">
        <h3>
          <el-icon><Key /></el-icon>
          MiniMax API Key
        </h3>
        <el-input
          v-model="apiKey"
          type="password"
          placeholder="请输入 API Key"
          show-password
          clearable
        />
      </div>

      <!-- 开始分析按钮 -->
      <div class="analyze-actions">
        <el-button
          type="primary"
          size="large"
          :disabled="!canAnalyze || analyzing"
          :loading="analyzing"
          @click="handleAnalyze"
        >
          <el-icon v-if="!analyzing"><Reading /></el-icon>
          {{ analyzing ? '分析中...' : '开始分析' }}
        </el-button>
      </div>
    </div>

    <!-- 分析进度对话框 -->
    <el-dialog
      v-model="showProgressDialog"
      title="AI 文献分析"
      width="800px"
      :close-on-click-modal="false"
    >
      <div class="analyze-progress">
        <el-progress
          :percentage="progressPercent"
          :status="progressStatus"
          :indeterminate="true"
        />
        <div class="progress-text">{{ progressText }}</div>

        <div class="generated-content" v-html="generatedContent"></div>
      </div>
      <template #footer>
        <el-button @click="cancelAnalysis" :disabled="!analyzing">取消</el-button>
        <el-button type="primary" :disabled="!analysisComplete" @click="handleSave">
          保存阅读指南
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { DataAnalysis, Document, Key, Reading } from '@element-plus/icons-vue'
import { useLiteratureStore } from '@/stores/literatureStore'

const router = useRouter()
const store = useLiteratureStore()

const mode = ref('upload')
const isDragging = ref(false)
const selectedFile = ref(null)
const selectedLiteratureId = ref(null)
const literatureList = ref([])
const loadingLiterature = ref(false)
const apiKey = ref('')
const analyzing = ref(false)
const showProgressDialog = ref(false)
const progressPercent = ref(0)
const progressStatus = ref('')
const progressText = ref('')
const generatedContent = ref('')
const analysisComplete = ref(false)

let eventSource = null

const canAnalyze = computed(() => {
  if (mode.value === 'upload') {
    return selectedFile.value && apiKey.value
  }
  return selectedLiteratureId.value && apiKey.value
})

onMounted(async () => {
  await loadLiteratureList()
})

const loadLiteratureList = async () => {
  loadingLiterature.value = true
  try {
    await store.fetchLiteratureList({ page: 1, size: 100 })
    literatureList.value = store.literatures
  } catch (error) {
    ElMessage.error('加载文献列表失败')
  } finally {
    loadingLiterature.value = false
  }
}

const handleDragOver = () => {
  isDragging.value = true
}

const handleDragLeave = () => {
  isDragging.value = false
}

const handleDrop = (e) => {
  isDragging.value = false
  const files = Array.from(e.dataTransfer.files)
  if (files.length > 0) {
    selectFile(files[0])
  }
}

const handleFileSelect = (e) => {
  const files = Array.from(e.target.files)
  if (files.length > 0) {
    selectFile(files[0])
  }
}

const selectFile = (file) => {
  const validExtensions = ['pdf', 'doc', 'docx', 'md', 'markdown']
  const extension = file.name.split('.').pop().toLowerCase()
  if (!validExtensions.includes(extension)) {
    ElMessage.warning(`不支持的文件类型: ${file.name}`)
    return
  }
  selectedFile.value = file
}

const formatFileSize = (bytes) => {
  if (!bytes) return '0 B'
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return `${(bytes / Math.pow(k, i)).toFixed(1)} ${sizes[i]}`
}

const handleAnalyze = async () => {
  if (!canAnalyze.value) {
    ElMessage.warning('请选择文献并输入 API Key')
    return
  }

  analyzing.value = true
  showProgressDialog.value = true
  progressPercent.value = 30
  progressStatus.value = ''
  generatedContent.value = ''
  analysisComplete.value = false
  progressText.value = '正在连接 AI 服务...'

  try {
    if (mode.value === 'upload') {
      // 先上传文件
      progressText.value = '正在上传文件...'
      const result = await store.uploadLiterature(selectedFile.value, apiKey.value)
      // 然后生成指南
      await generateGuideForLiterature(result.id)
    } else {
      await generateGuideForLiterature(selectedLiteratureId.value)
    }
  } catch (error) {
    if (error.name !== 'AbortError') {
      ElMessage.error('分析失败: ' + error.message)
      progressStatus.value = 'exception'
      progressText.value = '分析失败'
    }
  } finally {
    analyzing.value = false
  }
}

const generateGuideForLiterature = async (literatureId) => {
  progressText.value = '正在分析文献内容...'
  progressPercent.value = 40

  return new Promise((resolve, reject) => {
    eventSource = store.generateReadingGuide(
      literatureId,
      apiKey.value,
      (content) => {
        generatedContent.value += content
        progressPercent.value = Math.min(progressPercent.value + 3, 90)
      },
      () => {
        analyzing.value = false
        analysisComplete.value = true
        progressPercent.value = 100
        progressStatus.value = 'success'
        progressText.value = '分析完成！'
        resolve()
      },
      (error) => {
        analyzing.value = false
        progressStatus.value = 'exception'
        progressText.value = `错误: ${error}`
        ElMessage.error(error)
        reject(error)
      }
    )
  })
}

const cancelAnalysis = () => {
  if (eventSource) {
    eventSource.close()
    eventSource = null
  }
  analyzing.value = false
  showProgressDialog.value = false
  ElMessage.info('已取消分析')
}

const handleSave = async () => {
  showProgressDialog.value = false
  ElMessage.success('阅读指南已保存')
  router.push(`/literature/${selectedLiteratureId.value || store.currentLiterature?.id}`)
}
</script>

<style lang="scss" scoped>
.analyze-view {
  max-width: 800px;
  margin: 0 auto;
}

.analyze-header {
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

.analyze-content {
  background: var(--color-bg-card);
  border-radius: var(--radius-lg);
  padding: var(--spacing-xl);
  box-shadow: var(--shadow-card);
  border: 1px solid var(--color-border-light);
}

.mode-tabs {
  margin-bottom: var(--spacing-xl);
}

.upload-mode {
  .upload-zone {
    border: 2px dashed var(--color-border-medium);
    border-radius: var(--radius-lg);
    padding: var(--spacing-2xl);
    text-align: center;
    transition: all 0.3s ease;
    cursor: pointer;
    margin-bottom: var(--spacing-lg);

    &:hover, &.is-dragging {
      border-color: var(--color-accent);
      background: rgba(30, 58, 95, 0.03);
    }

    .upload-icon {
      font-size: 2.5rem;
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
    }
  }

  .selected-file {
    display: flex;
    align-items: center;
    gap: var(--spacing-sm);
    padding: var(--spacing-md);
    background: var(--color-bg-secondary);
    border-radius: var(--radius-md);
    margin-bottom: var(--spacing-lg);

    .file-icon {
      font-size: 1.25rem;
      color: var(--color-accent);
    }

    .file-name {
      flex: 1;
      font-size: 0.875rem;
      color: var(--color-text-primary);
    }

    .file-size {
      font-size: 0.75rem;
      color: var(--color-text-muted);
    }
  }
}

.library-mode {
  margin-bottom: var(--spacing-xl);

  .el-select {
    width: 100%;
  }
}

.api-key-section {
  margin-bottom: var(--spacing-xl);

  h3 {
    display: flex;
    align-items: center;
    gap: var(--spacing-xs);
    font-size: 1rem;
    color: var(--color-text-primary);
    margin-bottom: var(--spacing-md);
  }
}

.analyze-actions {
  text-align: center;
}

.analyze-progress {
  .progress-text {
    text-align: center;
    margin: var(--spacing-md) 0;
    color: var(--color-text-secondary);
  }

  .generated-content {
    max-height: 400px;
    overflow-y: auto;
    padding: var(--spacing-lg);
    background: var(--color-bg-secondary);
    border-radius: var(--radius-md);
    margin-top: var(--spacing-md);
    line-height: 1.8;
  }
}
</style>