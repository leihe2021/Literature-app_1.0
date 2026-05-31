<template>
  <div class="literature-detail-view">
    <div v-if="store.detailLoading" class="loading-state">
      <div class="loading-skeleton">
        <div class="skeleton-line title"></div>
        <div class="skeleton-line meta"></div>
        <div class="skeleton-block"></div>
      </div>
    </div>

    <template v-else-if="literature">
      <!-- 返回导航 -->
      <nav class="back-nav">
        <button class="back-btn" @click="$router.back()">
          <svg class="back-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M19 12H5M12 19l-7-7 7-7"/>
          </svg>
          返回文献库
        </button>
      </nav>

      <!-- 主信息卡片 -->
      <article class="detail-card">
        <header class="card-header">
          <div class="header-meta">
            <span class="file-badge" :class="literature.fileType?.toLowerCase()">
              <svg class="file-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <path d="M14 2H6a2 2 0 00-2 2v16a2 2 0 002 2h12a2 2 0 002-2V8z"/>
                <path d="M14 2v6h6M16 13H8M16 17H8M10 9H8"/>
              </svg>
              {{ literature.fileType?.toUpperCase() }}
            </span>
            <span class="status-badge" :class="literature.status">
              <span class="status-dot"></span>
              {{ getStatusText(literature.status) }}
            </span>
          </div>
          <div class="header-actions">
            <el-button @click="handlePreview" v-if="literature.fileType?.toLowerCase() === 'pdf'">
              <svg class="btn-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <path d="M2 3h6a4 4 0 014 4v14a3 3 0 00-3-3H2z"/>
                <path d="M22 3h-6a4 4 0 00-4 4v14a3 3 0 013-3h7z"/>
              </svg>
              在线阅读
            </el-button>
            <el-button @click="handleDownload">
              <svg class="btn-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <path d="M21 15v4a2 2 0 01-2 2H5a2 2 0 01-2-2v-4M7 10l5 5 5-5M12 15V3"/>
              </svg>
              下载
            </el-button>
            <el-button type="danger" @click="handleDelete">
              <svg class="btn-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <path d="M3 6h18M19 6v14a2 2 0 01-2 2H7a2 2 0 01-2-2V6m3 0V4a2 2 0 012-2h4a2 2 0 012 2v2"/>
              </svg>
              删除
            </el-button>
          </div>
        </header>

        <h1 class="literature-title">{{ literature.originalName }}</h1>

        <div class="literature-meta-grid">
          <div class="meta-item">
            <span class="meta-label">文件大小</span>
            <span class="meta-value">{{ formatFileSize(literature.fileSize) }}</span>
          </div>
          <div class="meta-item">
            <span class="meta-label">上传时间</span>
            <span class="meta-value">{{ formatDate(literature.createTime) }}</span>
          </div>
          <div v-if="literature.contentLength" class="meta-item">
            <span class="meta-label">内容字数</span>
            <span class="meta-value">{{ literature.contentLength.toLocaleString() }} 字</span>
          </div>
          <div class="meta-item tags-item">
            <span class="meta-label">标签</span>
            <div class="tags-display">
              <el-tag
                v-for="tag in parseTags(literature.tags)"
                :key="tag"
                closable
                @close="handleRemoveTag(tag)"
                class="tag"
              >
                {{ tag }}
              </el-tag>
              <el-input
                v-if="addingTag"
                ref="tagInputRef"
                v-model="newTag"
                size="small"
                class="tag-input"
                @keyup.enter="handleAddTag"
                @blur="handleAddTag"
              />
              <el-button v-else size="small" @click="startAddTag" class="add-tag-btn">
                + 添加标签
              </el-button>
            </div>
          </div>
        </div>

        <div v-if="literature.description" class="description-section">
          <h3 class="section-title">
            <svg class="section-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M4 6h16M4 12h16M4 18h12"/>
            </svg>
            文献简介
          </h3>
          <p class="description-text">{{ literature.description }}</p>
        </div>
      </article>

      <!-- 阅读指南区域 -->
      <section class="guide-section">
        <header class="section-header">
          <h2 class="section-title">
            <svg class="section-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M2 3h6a4 4 0 014 4v14a3 3 0 00-3-3H2z"/>
              <path d="M22 3h-6a4 4 0 00-4 4v14a3 3 0 013-3h7z"/>
            </svg>
            AI 阅读指南
          </h2>
          <el-button
            v-if="!literature.readingGuide"
            type="primary"
            @click="showGenerateDialog = true"
          >
            <svg class="btn-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M12 2L2 7l10 5 10-5-10-5zM2 17l10 5 10-5M2 12l10 5 10-5"/>
            </svg>
            生成指南
          </el-button>
        </header>

        <div v-if="literature.readingGuide" class="guide-content">
          <div class="markdown-body" v-html="renderedGuide"></div>
        </div>

        <div v-else-if="!showGenerateDialog" class="guide-empty">
          <div class="empty-illustration">
            <svg viewBox="0 0 120 80" fill="none">
              <rect x="20" y="10" width="80" height="60" rx="4" stroke="currentColor" stroke-width="2" opacity="0.3"/>
              <path d="M40 35l15 15 25-25" stroke="var(--color-accent)" stroke-width="2" opacity="0.5"/>
              <circle cx="90" cy="60" r="15" stroke="currentColor" stroke-width="2" opacity="0.3"/>
              <path d="M85 60h10M90 55v10" stroke="var(--color-accent)" stroke-width="2" opacity="0.5"/>
            </svg>
          </div>
          <p>暂无阅读指南</p>
          <el-button type="primary" @click="showGenerateDialog = true">
            生成 AI 阅读指南
          </el-button>
        </div>
      </section>
    </template>

    <!-- 生成指南对话框 -->
    <el-dialog
      v-model="showGenerateDialog"
      title="生成阅读指南"
      width="600px"
      :close-on-click-modal="false"
      class="generate-dialog"
    >
      <div class="dialog-content">
        <p class="dialog-hint">
          请输入 MiniMax API Key，AI 将分析文献内容并生成阅读指南。
        </p>
        <el-input
          v-model="apiKey"
          type="password"
          placeholder="请输入 API Key"
          show-password
          clearable
          size="large"
        />
      </div>
      <template #footer>
        <el-button @click="showGenerateDialog = false">取消</el-button>
        <el-button
          type="primary"
          :disabled="!apiKey || generating"
          @click="handleGenerateGuide"
        >
          {{ generating ? '生成中...' : '开始生成' }}
        </el-button>
      </template>
    </el-dialog>

    <!-- 生成进度对话框 -->
    <el-dialog
      v-model="showProgressDialog"
      title="生成阅读指南"
      width="700px"
      :close-on-click-modal="false"
      class="progress-dialog"
    >
      <div class="progress-content">
        <div class="progress-header">
          <el-progress
            type="circle"
            :percentage="progressPercent"
            :status="progressStatus"
            :width="80"
          />
          <div class="progress-info">
            <span class="progress-text">{{ progressText }}</span>
            <span class="progress-hint">AI 正在分析文献内容，请稍候...</span>
          </div>
        </div>
        <div class="stream-content">
          <div class="stream-header">
            <span>生成内容预览</span>
            <span v-if="generating" class="streaming-badge">
              <span class="dot"></span>流式输出中
            </span>
          </div>
          <div class="stream-body" v-html="renderedStreamContent"></div>
        </div>
      </div>
      <template #footer>
        <el-button @click="cancelGeneration" :disabled="!generating">取消</el-button>
        <el-button
          type="primary"
          :disabled="!guideComplete"
          @click="handleSaveGuide"
        >
          保存到文献
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { marked } from 'marked'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useLiteratureStore } from '@/stores/literatureStore'

const route = useRoute()
const router = useRouter()
const store = useLiteratureStore()

const literature = computed(() => store.currentLiterature)
const renderedGuide = computed(() => {
  if (!literature.value?.readingGuide) return ''
  return marked(literature.value.readingGuide)
})

const showGenerateDialog = ref(false)
const showProgressDialog = ref(false)
const apiKey = ref('')
const generating = ref(false)
const guideComplete = ref(false)
const progressPercent = ref(0)
const progressStatus = ref('')
const progressText = ref('正在连接 AI 服务...')
const streamContent = ref('')
const renderedStreamContent = computed(() => marked(streamContent.value))

const addingTag = ref(false)
const newTag = ref('')
const tagInputRef = ref(null)

let cancelStream = null

onMounted(async () => {
  const id = route.params.id
  await store.fetchLiteratureDetail(id)
})

onBeforeUnmount(() => {
  if (cancelStream) {
    cancelStream()
    cancelStream = null
  }
})

const handleGenerateGuide = () => {
  showGenerateDialog.value = false
  showProgressDialog.value = true
  generating.value = true
  guideComplete.value = false
  streamContent.value = ''
  progressPercent.value = 10
  progressStatus.value = ''
  progressText.value = '正在分析文献内容...'

  store.generateReadingGuide(
    literature.value.id,
    apiKey.value,
    (content) => {
      streamContent.value += content
      progressPercent.value = Math.min(progressPercent.value + 2, 90)
    },
    () => {
      generating.value = false
      guideComplete.value = true
      progressPercent.value = 100
      progressStatus.value = 'success'
      progressText.value = '生成完成！'
    },
    (error) => {
      generating.value = false
      progressStatus.value = 'exception'
      progressText.value = `错误: ${error}`
      ElMessage.error(error)
    }
  )
}

const cancelGeneration = () => {
  if (cancelStream) {
    cancelStream()
    cancelStream = null
  }
  generating.value = false
  showProgressDialog.value = false
  ElMessage.info('已取消生成')
}

const handleSaveGuide = async () => {
  ElMessage.success('阅读指南已保存')
  showProgressDialog.value = false
  await store.fetchLiteratureDetail(literature.value.id)
}

const handleDownload = () => {
  window.open(`/api/literature/download/${literature.value.id}`, '_blank')
}

const handlePreview = () => {
  window.open(`/api/literature/download/${literature.value.id}`, '_blank')
}

const handleDelete = async () => {
  try {
    await ElMessageBox.confirm(
      '确定要删除这篇文献吗？此操作不可恢复。',
      '删除确认',
      { confirmButtonText: '确定删除', cancelButtonText: '取消', type: 'warning' }
    )
    await store.deleteLiterature(literature.value.id)
    ElMessage.success('删除成功')
    router.push('/literature')
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

const parseTags = (tags) => {
  if (!tags) return []
  return tags.split(',').filter(Boolean).map(t => t.trim())
}

const startAddTag = async () => {
  addingTag.value = true
  newTag.value = ''
  await nextTick()
  tagInputRef.value?.focus()
}

const handleAddTag = async () => {
  const tag = newTag.value.trim()
  if (!tag) {
    addingTag.value = false
    return
  }
  const currentTags = parseTags(literature.value.tags)
  if (!currentTags.includes(tag)) {
    currentTags.push(tag)
    const updatedTags = currentTags.join(',')
    try {
      await store.updateLiteratureTags(literature.value.id, updatedTags)
      literature.value.tags = updatedTags
      ElMessage.success('标签已添加')
    } catch (error) {
      ElMessage.error('添加标签失败')
    }
  }
  addingTag.value = false
  newTag.value = ''
}

const handleRemoveTag = async (tag) => {
  const currentTags = parseTags(literature.value.tags)
  const updatedTags = currentTags.filter(t => t !== tag).join(',')
  try {
    await store.updateLiteratureTags(literature.value.id, updatedTags)
    literature.value.tags = updatedTags
    ElMessage.success('标签已删除')
  } catch (error) {
    ElMessage.error('删除标签失败')
  }
}

const formatFileSize = (bytes) => {
  if (!bytes) return '-'
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return `${(bytes / Math.pow(k, i)).toFixed(1)} ${sizes[i]}`
}

const formatDate = (date) => {
  if (!date) return '-'
  return new Date(date).toLocaleDateString('zh-CN', {
    year: 'numeric',
    month: 'long',
    day: 'numeric'
  })
}

const getStatusText = (status) => {
  const map = { pending: '待处理', completed: '已完成', failed: '失败' }
  return map[status] || status
}
</script>

<style lang="scss" scoped>
.literature-detail-view {
  max-width: 900px;
  margin: 0 auto;
  padding: var(--spacing-xl);
}

// 返回导航
.back-nav {
  margin-bottom: var(--spacing-lg);

  .back-btn {
    display: inline-flex;
    align-items: center;
    gap: var(--spacing-sm);
    padding: var(--spacing-sm) var(--spacing-md);
    font-size: 0.875rem;
    font-weight: 500;
    color: var(--color-text-secondary);
    background: transparent;
    border: 1px solid var(--color-border);
    border-radius: var(--radius-md);
    cursor: pointer;
    transition: all var(--transition-fast);

    .back-icon {
      width: 16px;
      height: 16px;
    }

    &:hover {
      color: var(--color-accent);
      border-color: var(--color-accent);
      background: rgba(30, 58, 95, 0.03);
    }
  }
}

// 主卡片
.detail-card {
  background: var(--color-bg-card);
  border-radius: var(--radius-lg);
  padding: var(--spacing-xl);
  box-shadow: var(--shadow-card);
  border: 1px solid var(--color-border-light);
  margin-bottom: var(--spacing-lg);

  .card-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: var(--spacing-lg);

    .header-meta {
      display: flex;
      align-items: center;
      gap: var(--spacing-md);
    }

    .file-badge {
      display: inline-flex;
      align-items: center;
      gap: 6px;
      padding: 6px 12px;
      font-size: 0.6875rem;
      font-weight: 700;
      letter-spacing: 0.05em;
      border-radius: var(--radius-sm);

      .file-icon {
        width: 14px;
        height: 14px;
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

    .status-badge {
      display: inline-flex;
      align-items: center;
      gap: 6px;
      padding: 6px 12px;
      font-size: 0.8125rem;
      font-weight: 500;
      border-radius: var(--radius-sm);
      background: var(--color-bg-secondary);

      .status-dot {
        width: 6px;
        height: 6px;
        border-radius: 50%;
      }

      &.pending .status-dot {
        background: var(--color-warning);
      }

      &.completed .status-dot {
        background: var(--color-success);
      }

      &.failed .status-dot {
        background: var(--color-error);
      }
    }

    .header-actions {
      display: flex;
      gap: var(--spacing-sm);

      :deep(.el-button) {
        .btn-icon {
          width: 16px;
          height: 16px;
          margin-right: 6px;
        }
      }
    }
  }

  .literature-title {
    font-family: var(--font-display);
    font-size: 1.75rem;
    font-weight: 700;
    color: var(--color-text-primary);
    line-height: 1.3;
    margin-bottom: var(--spacing-lg);
    letter-spacing: -0.01em;
  }

  .literature-meta-grid {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(140px, 1fr));
    gap: var(--spacing-md);
    padding: var(--spacing-lg);
    background: var(--color-bg-secondary);
    border-radius: var(--radius-md);
    margin-bottom: var(--spacing-lg);

    .meta-item {
      display: flex;
      flex-direction: column;
      gap: 4px;

      .meta-label {
        font-size: 0.75rem;
        font-weight: 500;
        color: var(--color-text-muted);
        text-transform: uppercase;
        letter-spacing: 0.05em;
      }

      .meta-value {
        font-size: 0.9375rem;
        color: var(--color-text-primary);
      }
    }

    .tags-item {
      grid-column: span 2;

      .tags-display {
        display: flex;
        flex-wrap: wrap;
        gap: 6px;
        margin-top: 4px;
        align-items: center;

        .tag {
          margin: 0;
        }

        .tag-input {
          width: 100px;
        }

        .add-tag-btn {
          height: 24px;
          font-size: 0.75rem;
          padding: 0 8px;
        }
      }
    }
  }

  .description-section {
    .section-title {
      display: flex;
      align-items: center;
      gap: var(--spacing-sm);
      font-size: 0.875rem;
      font-weight: 600;
      color: var(--color-text-secondary);
      margin-bottom: var(--spacing-sm);

      .section-icon {
        width: 16px;
        height: 16px;
        opacity: 0.7;
      }
    }

    .description-text {
      font-size: 0.9375rem;
      line-height: 1.7;
      color: var(--color-text-primary);
    }
  }
}

// 阅读指南区域
.guide-section {
  background: var(--color-bg-card);
  border-radius: var(--radius-lg);
  padding: var(--spacing-xl);
  box-shadow: var(--shadow-card);
  border: 1px solid var(--color-border-light);

  .section-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: var(--spacing-lg);

    .section-title {
      display: flex;
      align-items: center;
      gap: var(--spacing-sm);
      font-family: var(--font-display);
      font-size: 1.25rem;
      font-weight: 600;
      color: var(--color-text-primary);

      .section-icon {
        width: 20px;
        height: 20px;
        color: var(--color-accent);
      }
    }

    :deep(.el-button--primary) {
      background: var(--color-accent);
      border-color: var(--color-accent);

      .btn-icon {
        width: 16px;
        height: 16px;
        margin-right: 6px;
      }
    }
  }

  .guide-content {
    .markdown-body {
      padding: var(--spacing-lg);
      background: var(--color-bg-secondary);
      border-radius: var(--radius-md);
      line-height: 1.8;

      :deep(h1), :deep(h2), :deep(h3) {
        font-family: var(--font-display);
        font-weight: 600;
        color: var(--color-text-primary);
        margin: 1.5em 0 0.5em;

        &:first-child {
          margin-top: 0;
        }
      }

      :deep(h1) { font-size: 1.5rem; }
      :deep(h2) { font-size: 1.25rem; }
      :deep(h3) { font-size: 1.125rem; }

      :deep(p) {
        margin-bottom: 1em;
        color: var(--color-text-secondary);
      }

      :deep(ul), :deep(ol) {
        margin: 1em 0;
        padding-left: 1.5em;

        li {
          margin-bottom: 0.5em;
          color: var(--color-text-secondary);
        }
      }

      :deep(code) {
        padding: 2px 6px;
        background: var(--color-bg-card);
        border-radius: var(--radius-sm);
        font-size: 0.875em;
        color: var(--color-accent);
      }

      :deep(pre) {
        padding: var(--spacing-md);
        background: var(--color-bg-card);
        border-radius: var(--radius-md);
        overflow-x: auto;

        code {
          padding: 0;
          background: transparent;
          color: var(--color-text-primary);
        }
      }

      :deep(blockquote) {
        margin: 1em 0;
        padding: var(--spacing-md);
        border-left: 3px solid var(--color-accent);
        background: var(--color-bg-card);
        color: var(--color-text-secondary);
      }
    }
  }

  .guide-empty {
    text-align: center;
    padding: var(--spacing-xl);

    .empty-illustration {
      margin-bottom: var(--spacing-md);

      svg {
        width: 120px;
        height: 80px;
        color: var(--color-text-muted);
      }
    }

    p {
      color: var(--color-text-muted);
      margin-bottom: var(--spacing-lg);
    }
  }
}

// 加载状态
.loading-state {
  padding: var(--spacing-xl);
  background: var(--color-bg-card);
  border-radius: var(--radius-lg);
  border: 1px solid var(--color-border-light);

  .loading-skeleton {
    .skeleton-line {
      height: 20px;
      background: linear-gradient(90deg, var(--color-bg-secondary) 25%, var(--color-border-light) 50%, var(--color-bg-secondary) 75%);
      background-size: 200% 100%;
      animation: shimmer 1.5s infinite;
      border-radius: var(--radius-sm);
      margin-bottom: var(--spacing-md);

      &.title {
        width: 60%;
        height: 28px;
      }

      &.meta {
        width: 40%;
      }
    }

    .skeleton-block {
      height: 200px;
      background: linear-gradient(90deg, var(--color-bg-secondary) 25%, var(--color-border-light) 50%, var(--color-bg-secondary) 75%);
      background-size: 200% 100%;
      animation: shimmer 1.5s infinite;
      border-radius: var(--radius-md);
      margin-top: var(--spacing-lg);
    }
  }
}

@keyframes shimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}

// 生成对话框
:deep(.generate-dialog), :deep(.progress-dialog) {
  .el-dialog {
    border-radius: 16px;
  }

  .el-dialog__header {
    padding: var(--spacing-lg) var(--spacing-xl);
    border-bottom: 1px solid var(--color-border-light);
  }

  .el-dialog__body {
    padding: var(--spacing-lg) var(--spacing-xl);
  }

  .el-dialog__footer {
    padding: var(--spacing-md) var(--spacing-xl);
    border-top: 1px solid var(--color-border-light);
  }
}

.dialog-content {
  .dialog-hint {
    font-size: 0.875rem;
    color: var(--color-text-secondary);
    margin-bottom: var(--spacing-md);
  }
}

.progress-content {
  .progress-header {
    display: flex;
    align-items: center;
    gap: var(--spacing-lg);
    margin-bottom: var(--spacing-lg);

    .progress-info {
      display: flex;
      flex-direction: column;
      gap: 4px;

      .progress-text {
        font-size: 1rem;
        font-weight: 500;
        color: var(--color-text-primary);
      }

      .progress-hint {
        font-size: 0.8125rem;
        color: var(--color-text-muted);
      }
    }
  }

  .stream-content {
    background: var(--color-bg-secondary);
    border-radius: var(--radius-md);
    overflow: hidden;

    .stream-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: var(--spacing-sm) var(--spacing-md);
      background: rgba(30, 58, 95, 0.05);
      border-bottom: 1px solid var(--color-border-light);
      font-size: 0.8125rem;
      color: var(--color-text-secondary);

      .streaming-badge {
        display: flex;
        align-items: center;
        gap: 6px;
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

    .stream-body {
      max-height: 300px;
      overflow-y: auto;
      padding: var(--spacing-md);
      line-height: 1.7;
      font-size: 0.875rem;
    }
  }
}
</style>