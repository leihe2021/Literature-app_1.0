<template>
  <div class="literature-list-view">
    <!-- 页面标题区域 -->
    <header class="page-header">
      <div class="header-content">
        <div class="header-text">
          <h1 class="page-title">
            <span class="title-decorative">//</span>
            文献库
          </h1>
          <p class="header-subtitle">管理与组织您的学术文献收藏</p>
        </div>
        <div class="header-stats">
          <div class="stat-item">
            <span class="stat-number">{{ store.total }}</span>
            <span class="stat-label">文献</span>
          </div>
          <div class="stat-divider"></div>
          <div class="stat-item">
            <span class="stat-number">{{ completedCount }}</span>
            <span class="stat-label">已完成</span>
          </div>
        </div>
      </div>
      <div class="header-actions">
        <el-button @click="showBatchImportModal = true">
          <svg class="btn-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <rect x="3" y="3" width="18" height="18" rx="2"/>
            <path d="M8 12h8M12 8v8"/>
          </svg>
          批量导入
        </el-button>
        <el-button type="primary" size="large" @click="showImportModal = true">
          <svg class="btn-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M12 5v14M5 12l7 7 7-7"/>
          </svg>
          导入文献
        </el-button>
      </div>
    </header>

    <!-- 筛选区域 -->
    <div class="filter-section">
      <div class="filter-row">
        <div class="search-field">
          <el-input
            v-model="searchKeyword"
            placeholder="搜索文献名称、描述或标签..."
            clearable
            size="large"
            :prefix-icon="Search"
            @input="debouncedSearch"
          >
          </el-input>
        </div>
        <div class="filter-actions">
          <el-select v-model="statusFilter" placeholder="状态筛选" clearable @change="handleFilterChange">
            <el-option label="全部" value="" />
            <el-option label="待处理" value="pending" />
            <el-option label="已完成" value="completed" />
            <el-option label="处理失败" value="failed" />
          </el-select>
          <el-select v-model="fileTypeFilter" placeholder="文件类型" clearable @change="handleFilterChange">
            <el-option label="全部" value="" />
            <el-option label="PDF" value="pdf" />
            <el-option label="Word" value="doc" />
            <el-option label="Markdown" value="md" />
          </el-select>
        </div>
      </div>
    </div>

    <!-- 文献列表表格 -->
    <div class="literature-table-wrapper">
      <el-table
        v-loading="store.listLoading"
        :data="store.literatures"
        class="literature-table"
        @row-click="handleRowClick"
      >
        <el-table-column label="文献信息" min-width="280">
          <template #default="{ row }">
            <div class="literature-info">
              <div class="literature-icon" :class="row.fileType?.toLowerCase()">
                <span class="file-extension">{{ row.fileType?.toUpperCase() || 'FILE' }}</span>
              </div>
              <div class="literature-details">
                <h4 class="literature-name">{{ row.originalName }}</h4>
                <p v-if="row.description" class="literature-desc">{{ row.description }}</p>
              </div>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="标签" width="180">
          <template #default="{ row }">
            <div class="tags-cell">
              <span
                v-for="tag in parseTags(row.tags).slice(0, 2)"
                :key="tag"
                class="table-tag"
              >
                {{ tag }}
              </span>
              <span v-if="parseTags(row.tags).length > 2" class="more-tags">
                +{{ parseTags(row.tags).length - 2 }}
              </span>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <div class="status-cell">
              <span class="status-dot" :class="row.status"></span>
              <span class="status-text">{{ getStatusText(row.status) }}</span>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="大小" width="90">
          <template #default="{ row }">
            <span class="meta-value">{{ formatFileSize(row.fileSize) }}</span>
          </template>
        </el-table-column>

        <el-table-column label="字数" width="90">
          <template #default="{ row }">
            <span class="meta-value">{{ row.contentLength || '-' }}</span>
          </template>
        </el-table-column>

        <el-table-column label="更新时间" width="120">
          <template #default="{ row }">
            <span class="meta-value">{{ formatDate(row.updateTime || row.createTime) }}</span>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="140" align="center">
          <template #default="{ row }">
            <div class="action-buttons">
              <el-button text circle @click.stop="handleDownload(row)" title="下载文件">
                <el-icon><Download /></el-icon>
              </el-button>
              <el-dropdown trigger="click" @command="(cmd) => handleAction(cmd, row)">
                <el-button text circle>
                  <el-icon><MoreFilled /></el-icon>
                </el-button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item command="view">查看详情</el-dropdown-item>
                    <el-dropdown-item command="guide" :disabled="!row.readingGuide">阅读指南</el-dropdown-item>
                    <el-dropdown-item command="delete" divided>删除文献</el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </div>
          </template>
        </el-table-column>

        <template #empty>
          <div class="empty-state">
            <div class="empty-illustration">
              <svg viewBox="0 0 120 120" class="empty-svg">
                <rect x="20" y="30" width="80" height="60" rx="4" fill="none" stroke="currentColor" stroke-width="2" opacity="0.3"/>
                <line x1="35" y1="50" x2="85" y2="50" stroke="currentColor" stroke-width="2" opacity="0.3"/>
                <line x1="35" y1="60" x2="75" y2="60" stroke="currentColor" stroke-width="2" opacity="0.3"/>
                <line x1="35" y1="70" x2="65" y2="70" stroke="currentColor" stroke-width="2" opacity="0.3"/>
                <circle cx="90" cy="80" r="20" fill="var(--color-bg-secondary)" stroke="currentColor" stroke-width="2"/>
                <path d="M85 80l5 5 10-10" stroke="var(--color-accent)" stroke-width="2" fill="none"/>
              </svg>
            </div>
            <h3>暂无文献</h3>
            <p>点击上方「导入文献」按钮添加您的第一篇文献</p>
            <el-button type="primary" @click="showImportModal = true">导入文献</el-button>
          </div>
        </template>
      </el-table>
    </div>

    <!-- 分页 -->
    <footer class="pagination-footer" v-if="store.total > 0">
      <span class="pagination-info">
        显示 {{ (currentPage - 1) * pageSize + 1 }} - {{ Math.min(currentPage * pageSize, store.total) }} 条，共 {{ store.total }} 条
      </span>
      <el-pagination
        v-model:current-page="currentPage"
        :page-size="pageSize"
        :total="store.total"
        :pager-count="5"
        layout="prev, pager, next"
        @current-change="handlePageChange"
      />
    </footer>

    <!-- 导入文献模态框 -->
    <ImportLiteratureModal v-model="showImportModal" @success="handleImportSuccess" />
    <!-- 批量导入模态框 -->
    <BatchImportModal v-model="showBatchImportModal" @success="handleBatchImportSuccess" />
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Search, MoreFilled, Download } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useLiteratureStore } from '@/stores/literatureStore'
import ImportLiteratureModal from '@/components/ImportLiteratureModal.vue'
import BatchImportModal from '@/components/BatchImportModal.vue'

const router = useRouter()
const store = useLiteratureStore()

const searchKeyword = ref('')
const currentPage = ref(1)
const pageSize = ref(12)
const statusFilter = ref('')
const fileTypeFilter = ref('')
const showImportModal = ref(false)
const showBatchImportModal = ref(false)

let searchTimer = null

const completedCount = computed(() => {
  return store.statusCounts.completed || 0
})

onMounted(() => {
  store.fetchLiteratureList({ pageNum: 1, pageSize: pageSize.value })
  store.fetchStatusCounts()
})

const debouncedSearch = () => {
  clearTimeout(searchTimer)
  searchTimer = setTimeout(() => {
    handleSearch()
  }, 300)
}

const handleSearch = () => {
  currentPage.value = 1
  store.fetchLiteratureList({
    pageNum: 1,
    keyword: searchKeyword.value,
    status: statusFilter.value,
    fileType: fileTypeFilter.value
  })
}

const handleFilterChange = () => {
  currentPage.value = 1
  store.fetchLiteratureList({
    pageNum: 1,
    keyword: searchKeyword.value,
    status: statusFilter.value,
    fileType: fileTypeFilter.value
  })
}

const handlePageChange = (page) => {
  currentPage.value = page
  store.fetchLiteratureList({
    pageNum: page,
    keyword: searchKeyword.value,
    status: statusFilter.value,
    fileType: fileTypeFilter.value
  })
}

const handleRowClick = (row) => {
  router.push(`/literature/${row.id}`)
}

const handleAction = async (command, row) => {
  switch (command) {
    case 'view':
      router.push(`/literature/${row.id}`)
      break
    case 'guide':
      router.push(`/literature/${row.id}`)
      break
    case 'delete':
      try {
        await ElMessageBox.confirm(
          `确定要删除「${row.originalName}」吗？此操作不可恢复。`,
          '删除确认',
          { confirmButtonText: '确定删除', cancelButtonText: '取消', type: 'warning' }
        )
        await store.deleteLiterature(row.id)
        ElMessage.success('删除成功')
        store.fetchLiteratureList({ pageNum: currentPage.value })
      } catch (e) {
        if (e !== 'cancel') ElMessage.error('删除失败')
      }
      break
  }
}

const handleDownload = (row) => {
  window.open(`/api/literature/download/${row.id}`, '_blank')
}

const handleImportSuccess = () => {
  showImportModal.value = false
  store.fetchLiteratureList({ pageNum: currentPage.value })
}

const handleBatchImportSuccess = () => {
  showBatchImportModal.value = false
  store.fetchLiteratureList({ pageNum: currentPage.value })
}

const parseTags = (tags) => {
  if (!tags) return []
  return tags.split(',').filter(Boolean).map(t => t.trim())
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
  return new Date(date).toLocaleDateString('zh-CN', { month: 'short', day: 'numeric' })
}

const getStatusText = (status) => {
  const map = { pending: '待处理', completed: '已完成', failed: '失败' }
  return map[status] || status
}
</script>

<style lang="scss" scoped>
.literature-list-view {
  max-width: 1280px;
  margin: 0 auto;
  padding: var(--spacing-xl);
}

// 页面头部
.page-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: var(--spacing-xl);
  padding-bottom: var(--spacing-lg);
  border-bottom: 1px solid var(--color-border-light);

  .header-content {
    display: flex;
    align-items: flex-start;
    gap: var(--spacing-xl);
  }

  .header-text {
    .page-title {
      font-family: var(--font-display);
      font-size: 2.25rem;
      font-weight: 700;
      color: var(--color-text-primary);
      letter-spacing: -0.02em;
      line-height: 1.2;
      margin-bottom: var(--spacing-xs);

      .title-decorative {
        color: var(--color-accent);
        font-weight: 400;
        margin-right: var(--spacing-xs);
      }
    }

    .header-subtitle {
      font-size: 0.9375rem;
      color: var(--color-text-muted);
      letter-spacing: 0.01em;
    }
  }

  .header-stats {
    display: flex;
    align-items: center;
    gap: var(--spacing-lg);
    padding: var(--spacing-md) var(--spacing-lg);
    background: var(--color-bg-card);
    border-radius: var(--radius-lg);
    border: 1px solid var(--color-border-light);

    .stat-item {
      display: flex;
      flex-direction: column;
      align-items: center;
      min-width: 50px;

      .stat-number {
        font-family: var(--font-display);
        font-size: 1.5rem;
        font-weight: 600;
        color: var(--color-accent);
        line-height: 1;
      }

      .stat-label {
        font-size: 0.75rem;
        color: var(--color-text-muted);
        margin-top: var(--spacing-xs);
      }
    }

    .stat-divider {
      width: 1px;
      height: 32px;
      background: var(--color-border-light);
    }
  }

  .header-actions {
    :deep(.el-button--primary) {
      background: var(--color-accent);
      border-color: var(--color-accent);
      padding: 14px 28px;
      font-size: 0.9375rem;
      font-weight: 500;
      border-radius: var(--radius-md);
      transition: all var(--transition-normal);

      &:hover {
        background: var(--color-accent-hover);
        border-color: var(--color-accent-hover);
        transform: translateY(-2px);
        box-shadow: 0 4px 16px rgba(30, 58, 95, 0.25);
      }
    }

    .btn-icon {
      width: 18px;
      height: 18px;
      margin-right: var(--spacing-sm);
    }
  }
}

// 筛选区域
.filter-section {
  background: var(--color-bg-card);
  border-radius: var(--radius-lg);
  padding: var(--spacing-lg);
  margin-bottom: var(--spacing-lg);
  border: 1px solid var(--color-border-light);

  .filter-row {
    display: flex;
    gap: var(--spacing-md);
    align-items: center;
  }

  .search-field {
    flex: 1;
    max-width: 400px;

    :deep(.el-input__wrapper) {
      padding: 4px 16px;
      border-radius: var(--radius-md);
      box-shadow: none;
      border: 1px solid var(--color-border);

      &:hover, &.is-focus {
        border-color: var(--color-accent);
      }
    }
  }

  .filter-actions {
    display: flex;
    gap: var(--spacing-sm);

    :deep(.el-select) {
      width: 140px;

      .el-input__wrapper {
        border-radius: var(--radius-md);
        box-shadow: none;
        border: 1px solid var(--color-border);
        background: var(--color-bg-primary);

        &:hover, &.is-focus {
          border-color: var(--color-accent);
        }
      }
    }
  }
}

// 表格区域
.literature-table-wrapper {
  background: var(--color-bg-card);
  border-radius: var(--radius-lg);
  border: 1px solid var(--color-border-light);
  overflow: hidden;

  :deep(.el-table) {
    --el-table-border-color: var(--color-border-light);
    --el-table-header-bg-color: var(--color-bg-secondary);
    font-family: var(--font-body);

    &::before {
      display: none;
    }

    .el-table__header th {
      font-weight: 600;
      font-size: 0.8125rem;
      color: var(--color-text-secondary);
      text-transform: uppercase;
      letter-spacing: 0.05em;
      padding: 16px 12px;
    }

    .el-table__row {
      cursor: pointer;
      transition: background var(--transition-fast);

      &:hover > td {
        background: var(--color-bg-secondary) !important;
      }

      td {
        padding: 16px 12px;
        border-bottom: 1px solid var(--color-border-light);
      }
    }
  }

  // 文献信息单元格
  .literature-info {
    display: flex;
    align-items: center;
    gap: var(--spacing-md);

    .literature-icon {
      width: 44px;
      height: 44px;
      display: flex;
      align-items: center;
      justify-content: center;
      border-radius: var(--radius-md);
      flex-shrink: 0;

      .file-extension {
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

    .literature-details {
      min-width: 0;

      .literature-name {
        font-family: var(--font-body);
        font-size: 0.9375rem;
        font-weight: 600;
        color: var(--color-text-primary);
        line-height: 1.4;
        margin-bottom: 2px;
        white-space: nowrap;
        overflow: hidden;
        text-overflow: ellipsis;
        max-width: 280px;
      }

      .literature-desc {
        font-size: 0.8125rem;
        color: var(--color-text-muted);
        white-space: nowrap;
        overflow: hidden;
        text-overflow: ellipsis;
        max-width: 280px;
      }
    }
  }

  // 标签单元格
  .tags-cell {
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
    align-items: center;

    .table-tag {
      padding: 2px 8px;
      font-size: 0.75rem;
      background: var(--color-bg-secondary);
      color: var(--color-accent);
      border-radius: var(--radius-sm);
      border: 1px solid rgba(30, 58, 95, 0.1);
    }

    .more-tags {
      font-size: 0.75rem;
      color: var(--color-text-muted);
    }
  }

  // 状态单元格
  .status-cell {
    display: flex;
    align-items: center;
    gap: 8px;

    .status-dot {
      width: 8px;
      height: 8px;
      border-radius: 50%;

      &.pending {
        background: var(--color-warning);
        box-shadow: 0 0 0 3px rgba(184, 134, 11, 0.15);
      }

      &.completed {
        background: var(--color-success);
        box-shadow: 0 0 0 3px rgba(46, 125, 74, 0.15);
      }

      &.failed {
        background: var(--color-error);
        box-shadow: 0 0 0 3px rgba(155, 44, 44, 0.15);
      }
    }

    .status-text {
      font-size: 0.875rem;
      color: var(--color-text-secondary);
    }
  }

  .meta-value {
    font-size: 0.875rem;
    color: var(--color-text-muted);
  }
}

// 操作按钮
.action-buttons {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;

  :deep(.el-button) {
    color: var(--color-text-muted);

    &:hover {
      color: var(--color-accent);
      background: rgba(30, 58, 95, 0.08);
    }
  }
}

// 空状态
.empty-state {
  padding: var(--spacing-2xl) var(--spacing-lg);
  text-align: center;

  .empty-illustration {
    margin-bottom: var(--spacing-lg);

    .empty-svg {
      width: 120px;
      height: 120px;
      color: var(--color-text-muted);
    }
  }

  h3 {
    font-family: var(--font-display);
    font-size: 1.25rem;
    color: var(--color-text-primary);
    margin-bottom: var(--spacing-sm);
  }

  p {
    color: var(--color-text-muted);
    margin-bottom: var(--spacing-lg);
  }
}

// 分页
.pagination-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: var(--spacing-lg);
  padding: var(--spacing-md) var(--spacing-lg);
  background: var(--color-bg-card);
  border-radius: var(--radius-lg);
  border: 1px solid var(--color-border-light);

  .pagination-info {
    font-size: 0.875rem;
    color: var(--color-text-muted);
  }

  :deep(.el-pagination) {
    --el-pagination-button-bg-color: var(--color-bg-card);
    --el-pagination-hover-color: var(--color-accent);

    .el-pager li {
      border-radius: var(--radius-sm);
      font-weight: 500;

      &.is-active {
        background: var(--color-accent);
      }
    }
  }
}
</style>