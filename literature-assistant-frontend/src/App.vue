<template>
  <div class="app-container">
    <!-- 顶部导航 -->
    <header class="app-header">
      <div class="header-content">
        <div class="logo" @click="$router.push('/')">
          <span class="logo-icon">📚</span>
          <span class="logo-text">文献阅读助手</span>
        </div>
        <nav class="header-nav">
          <router-link to="/literature" class="nav-link">
            <el-icon><Document /></el-icon>
            <span>文献库</span>
          </router-link>
          <router-link to="/upload" class="nav-link">
            <el-icon><Upload /></el-icon>
            <span>上传</span>
          </router-link>
          <router-link to="/analyze" class="nav-link">
            <el-icon><MagicStick /></el-icon>
            <span>智能分析</span>
          </router-link>
        </nav>
      </div>
    </header>

    <!-- 侧边栏 -->
    <aside class="app-sidebar">
      <div class="sidebar-section">
        <h3 class="sidebar-title">快速筛选</h3>
        <ul class="sidebar-menu">
          <li
            :class="['menu-item', { active: !activeFilter }]"
            @click="setFilter('')"
          >
            <el-icon><Folder /></el-icon>
            <span>全部文献</span>
            <span class="count">{{ store.total }}</span>
          </li>
          <li
            :class="['menu-item', { active: activeFilter === 'pending' }]"
            @click="setFilter('pending')"
          >
            <el-icon><Clock /></el-icon>
            <span>待处理</span>
            <span class="count">{{ store.statusCounts.pending }}</span>
          </li>
          <li
            :class="['menu-item', { active: activeFilter === 'completed' }]"
            @click="setFilter('completed')"
          >
            <el-icon><CircleCheck /></el-icon>
            <span>已完成</span>
            <span class="count">{{ store.statusCounts.completed }}</span>
          </li>
        </ul>
      </div>

      <div class="sidebar-section">
        <h3 class="sidebar-title">文件类型</h3>
        <div class="file-types">
          <span class="file-type-badge pdf">PDF</span>
          <span class="file-type-badge doc">DOC</span>
          <span class="file-type-badge docx">DOCX</span>
          <span class="file-type-badge md">MD</span>
        </div>
      </div>

      <div class="sidebar-section sidebar-footer">
        <p class="footer-text">学术文献管理</p>
        <p class="version">v1.0.0</p>
      </div>
    </aside>

    <!-- 主内容区 -->
    <main class="app-main">
      <router-view v-slot="{ Component }">
        <transition name="fade" mode="out-in">
          <component :is="Component" />
        </transition>
      </router-view>
    </main>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useLiteratureStore } from '@/stores/literatureStore'

const store = useLiteratureStore()
const activeFilter = ref('')

const setFilter = (filter) => {
  activeFilter.value = filter
  store.setQueryParams({ status: filter })
  store.fetchLiteratureList()
}

onMounted(() => {
  store.fetchLiteratureList()
  store.fetchStatusCounts()
})
</script>

<style lang="scss" scoped>
.app-container {
  display: grid;
  grid-template-columns: 260px 1fr;
  grid-template-rows: 64px 1fr;
  grid-template-areas:
    "header header"
    "sidebar main";
  min-height: 100vh;
  background: var(--color-bg-primary);
}

// 顶部导航
.app-header {
  grid-area: header;
  background: var(--color-bg-card);
  border-bottom: 1px solid var(--color-border);
  position: sticky;
  top: 0;
  z-index: 100;
  box-shadow: var(--shadow-sm);

  .header-content {
    display: flex;
    align-items: center;
    justify-content: space-between;
    height: 100%;
    padding: 0 var(--spacing-xl);
    max-width: 1600px;
    margin: 0 auto;
  }

  .logo {
    display: flex;
    align-items: center;
    gap: var(--spacing-sm);
    cursor: pointer;
    transition: opacity var(--transition-fast);

    &:hover {
      opacity: 0.8;
    }

    .logo-icon {
      font-size: 1.75rem;
    }

    .logo-text {
      font-family: var(--font-display);
      font-size: 1.25rem;
      font-weight: 600;
      color: var(--color-accent);
      letter-spacing: -0.01em;
    }
  }

  .header-nav {
    display: flex;
    gap: var(--spacing-xs);

    .nav-link {
      display: flex;
      align-items: center;
      gap: var(--spacing-xs);
      padding: var(--spacing-sm) var(--spacing-md);
      font-size: 0.9375rem;
      font-weight: 500;
      color: var(--color-text-secondary);
      border-radius: var(--radius-md);
      transition: all var(--transition-fast);

      &:hover {
        color: var(--color-accent);
        background: rgba(30, 58, 95, 0.05);
      }

      &.router-link-active {
        color: var(--color-accent);
        background: rgba(30, 58, 95, 0.08);
      }

      .el-icon {
        font-size: 1.1rem;
      }
    }
  }
}

// 侧边栏
.app-sidebar {
  grid-area: sidebar;
  background: var(--color-bg-card);
  border-right: 1px solid var(--color-border);
  padding: var(--spacing-lg);
  display: flex;
  flex-direction: column;
  gap: var(--spacing-xl);
  overflow-y: auto;

  .sidebar-section {
    .sidebar-title {
      font-family: var(--font-body);
      font-size: 0.75rem;
      font-weight: 600;
      text-transform: uppercase;
      letter-spacing: 0.05em;
      color: var(--color-text-muted);
      margin-bottom: var(--spacing-md);
      padding-left: var(--spacing-sm);
    }
  }

  .sidebar-menu {
    list-style: none;

    .menu-item {
      display: flex;
      align-items: center;
      gap: var(--spacing-sm);
      padding: var(--spacing-sm) var(--spacing-md);
      font-size: 0.9375rem;
      color: var(--color-text-secondary);
      border-radius: var(--radius-md);
      cursor: pointer;
      transition: all var(--transition-fast);

      &:hover {
        background: var(--color-bg-secondary);
        color: var(--color-text-primary);
      }

      &.active {
        background: rgba(30, 58, 95, 0.08);
        color: var(--color-accent);
        font-weight: 500;
      }

      .el-icon {
        font-size: 1rem;
      }

      .count {
        margin-left: auto;
        font-size: 0.8125rem;
        color: var(--color-text-muted);
      }
    }
  }

  .file-types {
    display: flex;
    flex-wrap: wrap;
    gap: var(--spacing-sm);

    .file-type-badge {
      padding: var(--spacing-xs) var(--spacing-sm);
      font-size: 0.75rem;
      font-weight: 600;
      border-radius: var(--radius-sm);
      text-transform: uppercase;

      &.pdf {
        background: rgba(220, 53, 69, 0.1);
        color: #DC3545;
      }
      &.doc {
        background: rgba(0, 123, 255, 0.1);
        color: #007BFF;
      }
      &.docx {
        background: rgba(0, 123, 255, 0.15);
        color: #0056b3;
      }
      &.md {
        background: rgba(40, 167, 69, 0.1);
        color: #28A745;
      }
    }
  }

  .sidebar-footer {
    margin-top: auto;
    padding-top: var(--spacing-lg);
    border-top: 1px solid var(--color-border-light);

    .footer-text {
      font-size: 0.8125rem;
      color: var(--color-text-muted);
      text-align: center;
    }

    .version {
      font-size: 0.75rem;
      color: var(--color-text-muted);
      text-align: center;
      margin-top: var(--spacing-xs);
    }
  }
}

// 主内容区
.app-main {
  grid-area: main;
  padding: var(--spacing-xl);
  overflow-y: auto;
  background: var(--color-bg-primary);
}

// 过渡动画
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>