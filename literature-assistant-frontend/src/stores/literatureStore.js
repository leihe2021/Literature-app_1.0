import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import axios from 'axios'

export const useLiteratureStore = defineStore('literature', () => {
  // ==================== 状态定义 ====================

  // 文献列表
  const literatures = ref([])
  const total = ref(0)

  // 状态统计
  const statusCounts = ref({
    total: 0,
    pending: 0,
    completed: 0,
    failed: 0
  })

  // 当前查看的文献详情
  const currentLiterature = ref(null)

  // 加载状态（分离 list 和 detail）
  const listLoading = ref(false)
  const detailLoading = ref(false)

  // API 错误信息
  const error = ref(null)

  // 查询参数（筛选、分页条件）
  const queryParams = ref({
    keyword: '',
    status: '',
    fileType: '',
    pageNum: 1,
    pageSize: 12
  })

  // ==================== 计算属性 ====================

  const hasLiterature = computed(() => literatures.value.length > 0)
  const totalPages = computed(() => Math.ceil(total.value / queryParams.value.pageSize))

  // ==================== 文献列表操作 ====================

  /**
   * 获取文献列表
   * @param {Object} params - 可选的查询参数，不传则使用 queryParams
   */
  async function fetchLiteratureList(params) {
    // 如果传入了参数，先更新 queryParams
    if (params) {
      queryParams.value = { ...queryParams.value, ...params }
    }

    listLoading.value = true
    error.value = null

    try {
      const response = await axios.get('/api/literature/page', {
        params: queryParams.value
      })
      if (response.data.code === 200) {
        literatures.value = response.data.data.records || []
        total.value = response.data.data.total || 0
      } else {
        throw new Error(response.data.message || '获取文献列表失败')
      }
    } catch (err) {
      error.value = {
        type: 'list',
        message: err.message || '获取文献列表失败',
        timestamp: Date.now()
      }
      console.error('获取文献列表失败:', err)
      throw err
    } finally {
      listLoading.value = false
    }
  }

  /**
   * 获取文献状态统计
   */
  async function fetchStatusCounts() {
    try {
      const response = await axios.get('/api/literature/status/counts')
      if (response.data.code === 200) {
        statusCounts.value = response.data.data
      }
    } catch (err) {
      console.error('获取状态统计失败:', err)
    }
  }

  /**
   * 获取单个文献详情
   * @param {Long} id - 文献 ID
   */
  async function fetchLiteratureDetail(id) {
    detailLoading.value = true
    error.value = null
    currentLiterature.value = null

    try {
      const response = await axios.get(`/api/literature/${id}`)
      if (response.data.code === 200) {
        currentLiterature.value = response.data.data
        return currentLiterature.value
      } else {
        throw new Error(response.data.message || '获取文献详情失败')
      }
    } catch (err) {
      error.value = {
        type: 'detail',
        message: err.message || '获取文献详情失败',
        timestamp: Date.now()
      }
      console.error('获取文献详情失败:', err)
      throw err
    } finally {
      detailLoading.value = false
    }
  }

  // ==================== 文献操作 ====================

  /**
   * 上传单个文献
   * @param {File} file - 文件对象
   * @param {String} apiKey - API 密钥
   */
  async function uploadLiterature(file, apiKey) {
    const formData = new FormData()
    formData.append('file', file)
    formData.append('apiKey', apiKey)

    listLoading.value = true
    error.value = null

    try {
      const response = await axios.post('/api/literature/upload', formData, {
        headers: { 'Content-Type': 'multipart/form-data' }
      })
      if (response.data.code === 200) {
        await fetchLiteratureList()
        return response.data.data
      } else {
        throw new Error(response.data.message || '上传失败')
      }
    } catch (err) {
      error.value = {
        type: 'upload',
        message: err.message || '上传文献失败',
        timestamp: Date.now()
      }
      console.error('上传文献失败:', err)
      throw err
    } finally {
      listLoading.value = false
    }
  }

  /**
   * 删除文献
   * @param {Long} id - 文献 ID
   */
  async function deleteLiterature(id) {
    error.value = null

    try {
      const response = await axios.post(`/api/literature/remove/${id}`)
      if (response.data.code === 200) {
        await fetchLiteratureList()
        return true
      } else {
        throw new Error(response.data.message || '删除失败')
      }
    } catch (err) {
      error.value = {
        type: 'delete',
        message: err.message || '删除文献失败',
        timestamp: Date.now()
      }
      console.error('删除文献失败:', err)
      throw err
    }
  }

  /**
   * 更新文献标签
   * @param {Long} id - 文献 ID
   * @param {String} tags - 标签字符串（逗号分隔）
   */
  async function updateLiteratureTags(id, tags) {
    error.value = null

    try {
      const response = await axios.put(`/api/literature/${id}/tags`, { tags })
      if (response.data.code === 200) {
        return true
      } else {
        throw new Error(response.data.message || '更新标签失败')
      }
    } catch (err) {
      error.value = {
        type: 'update',
        message: err.message || '更新标签失败',
        timestamp: Date.now()
      }
      console.error('更新标签失败:', err)
      throw err
    }
  }

  // ==================== SSE 流式接口 ====================

  /**
   * 生成阅读指南（SSE 流式）
   */
  function generateReadingGuide(id, apiKey, onMessage, onDone, onError) {
    let isDone = false

    fetch(`/api/literature/guide/${id}?apiKey=${encodeURIComponent(apiKey)}`, {
      method: 'GET',
      headers: {
        'Accept': 'text/event-stream'
      }
    }).then(response => {
      const reader = response.body.getReader()
      const decoder = new TextDecoder()

      function read() {
        reader.read().then(({ done, value }) => {
          if (done) {
            if (!isDone) {
              isDone = true
              onDone?.()
            }
            return
          }
          const text = decoder.decode(value)
          const lines = text.split('\n\n')

          for (const line of lines) {
            if (line.startsWith('data:')) {
              const data = line.substring(5).trim()
              if (data === '[DONE]') {
                isDone = true
                onDone?.()
              } else if (data.startsWith('[ERROR]')) {
                isDone = true
                onError?.(data.substring(7))
              } else if (data) {
                onMessage?.(data)
              }
            }
          }
          read()
        })
      }
      read()
    }).catch(error => {
      if (!isDone) {
        isDone = true
        onError?.(error.message)
      }
    })
  }

  /**
   * 分析文件内容（SSE 流式，不保存）
   */
  function analyzeFile(file, apiKey, onMessage, onDone, onError) {
    const formData = new FormData()
    formData.append('file', file)
    formData.append('apiKey', apiKey)

    fetch('/api/literature/analyze', {
      method: 'POST',
      body: formData,
      headers: {
        'Accept': 'text/event-stream'
      }
    }).then(response => {
      const reader = response.body.getReader()
      const decoder = new TextDecoder()

      function read() {
        reader.read().then(({ done, value }) => {
          if (done) {
            onDone?.()
            return
          }
          const text = decoder.decode(value)
          const lines = text.split('\n\n')

          for (const line of lines) {
            if (line.startsWith('data:')) {
              const data = line.substring(5).trim()
              if (data === '[DONE]') {
                onDone?.()
              } else if (data.startsWith('[ERROR]')) {
                onError?.(data.substring(7))
              } else {
                onMessage?.(data)
              }
            }
          }
          read()
        })
      }
      read()
    }).catch(error => {
      onError?.(error.message)
    })
  }

  /**
   * 批量导入文献（SSE 流式）
   */
  function batchUploadLiterature(files, apiKey, onProgress, onFileDone, onDone, onError) {
    const formData = new FormData()
    files.forEach(file => formData.append('files', file))
    formData.append('apiKey', apiKey)

    fetch('/api/literature/batch-upload', {
      method: 'POST',
      body: formData,
      headers: {
        'Accept': 'text/event-stream'
      }
    }).then(response => {
      const reader = response.body.getReader()
      const decoder = new TextDecoder()

      function read() {
        reader.read().then(({ done, value }) => {
          if (done) {
            onDone?.()
            return
          }
          const text = decoder.decode(value)
          const messages = text.split('\n\n')

          for (const msg of messages) {
            if (msg.startsWith('data:')) {
              const data = msg.substring(5).trim()
              if (data === '[DONE]') {
                onDone?.()
              } else if (data.startsWith('[ERROR]')) {
                onError?.(data.substring(7))
              } else {
                try {
                  const json = JSON.parse(data)
                  onFileDone?.(json)
                } catch (e) {
                  console.error('Parse error:', e)
                }
              }
            }
          }
          read()
        })
      }
      read()
    }).catch(error => {
      onError?.(error.message)
    })
  }

  // ==================== 查询参数管理 ====================

  /**
   * 更新查询参数
   * @param {Object} params - 要更新的参数
   */
  function setQueryParams(params) {
    queryParams.value = { ...queryParams.value, ...params }
  }

  /**
   * 重置查询参数
   */
  function resetQuery() {
    queryParams.value = {
      keyword: '',
      status: '',
      fileType: '',
      pageNum: 1,
      pageSize: 12
    }
  }

  /**
   * 清除错误状态
   */
  function clearError() {
    error.value = null
  }

  // ==================== 导出 ====================

  return {
    // 状态
    literatures,
    currentLiterature,
    total,
    statusCounts,
    listLoading,
    detailLoading,
    error,
    queryParams,

    // 计算属性
    hasLiterature,
    totalPages,

    // 方法
    fetchLiteratureList,
    fetchLiteratureDetail,
    fetchStatusCounts,
    uploadLiterature,
    deleteLiterature,
    updateLiteratureTags,
    generateReadingGuide,
    analyzeFile,
    batchUploadLiterature,
    setQueryParams,
    resetQuery,
    clearError
  }
})