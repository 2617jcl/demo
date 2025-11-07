import axios from 'axios'

// 配置axios
const api = axios.create({
  baseURL: 'http://localhost:8081/api/v1/testcases',
  timeout: 30000
})

// 响应拦截器
api.interceptors.response.use(
  response => response.data,
  error => {
    console.error('API Error:', error)
    return Promise.reject(error)
  }
)

export const testApi = {
  // 上传Word文档
  async uploadDocument(file) {
    const formData = new FormData()
    formData.append('file', file)
    return api.post('/upload', formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    })
  },

  // 获取所有测试用例
  async getAllTestCases() {
    return api.get('/')
  },

  // 获取测试用例详情
  async getTestCase(testId) {
    return api.get(`/${testId}`)
  },

  // 更新测试步骤
  async updateTestStep(testId, stepIndex, step) {
    return api.put(`/${testId}/steps/${stepIndex}`, step)
  },

  // 添加测试数据集
  async addDatasets(testId, tableData) {
    return api.post(`/${testId}/datasets`, { tableData })
  },

  // 更新数据集
  async updateDataset(datasetId, dataset) {
    return api.put(`/datasets/${datasetId}`, dataset)
  },

  // 删除数据集
  async deleteDataset(datasetId) {
    return api.delete(`/datasets/${datasetId}`)
  },

  // 执行单个测试
  async executeTest(testId, stopOnFailure = true) {
    return api.post(`/${testId}/execute`, null, {
      params: { stopOnFailure }
    })
  },

  // 异步执行测试
  async executeTestAsync(testId, stopOnFailure = true) {
    return api.post(`/${testId}/execute-async`, null, {
      params: { stopOnFailure }
    })
  },

  // 批量执行测试
  async batchExecute(testIds, stopOnFailure = false) {
    return api.post('/batch-execute', testIds, {
      params: { stopOnFailure }
    })
  },

  // 执行单个步骤
  async executeSingleStep(testId, step, datasetId) {
    return api.post(`/${testId}/execute-step`, {
      step,
      datasetId
    })
  },

  // 删除测试用例
  async deleteTestCase(testId) {
    return api.delete(`/${testId}`)
  },

  // 获取执行历史
  async getHistory(page = 0, size = 10) {
    return api.get('/history', {
      params: { page, size }
    })
  },

  // 健康检查
  async healthCheck() {
    return api.get('/health')
  }
}

// 步骤批量执行API（使用不同的baseURL）
const stepApi = axios.create({
  baseURL: 'http://localhost:8081/api/test/steps',
  timeout: 30000
})

stepApi.interceptors.response.use(
  response => response.data,
  error => {
    console.error('Step API Error:', error)
    return Promise.reject(error)
  }
)

export const stepBatchApi = {
  // 批量执行步骤
  async executeStepsBatch(request) {
    return stepApi.post('/batch-execute', request)
  },

  // 异步批量执行步骤
  async executeStepsBatchAsync(request) {
    return stepApi.post('/batch-execute-async', request)
  },

  // 从参数化测试执行选定步骤
  async executeStepsFromParameterized(request) {
    return stepApi.post('/execute-from-parameterized', request)
  },

  // 执行单个步骤
  async executeSingleStep(request) {
    return stepApi.post('/execute-single', request)
  },

  // 获取批次执行结果
  async getBatchResult(batchId) {
    return stepApi.get(`/batch/${batchId}`)
  },

  // 获取正在执行的批次
  async getRunningBatches() {
    return stepApi.get('/batches/running')
  },

  // 清理已完成的批次
  async cleanupCompletedBatches() {
    return stepApi.delete('/batches/cleanup')
  }
}