import axios from 'axios'

// 配置axios
const api = axios.create({
  baseURL: 'http://localhost:8081/api/v1/testcases',
  timeout: 300000 // 5分钟超时，支持长时间运行的测试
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
    return executionApi.post(`/executions/testcases/${testId}`, null, {
      params: { stopOnFailure }
    })
  },

  // 异步执行测试
  async executeTestAsync(testId, stopOnFailure = true) {
    return executionApi.post(`/executions/testcases/${testId}/async`, null, {
      params: { stopOnFailure }
    })
  },

  // 批量执行测试
  async batchExecute(testIds, stopOnFailure = false) {
    return executionApi.post('/executions/testcases/batch', testIds, {
      params: { stopOnFailure }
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

// 执行相关API（使用不同的baseURL）
const executionApi = axios.create({
  baseURL: 'http://localhost:8081/api/v1',
  timeout: 300000 // 5分钟超时，支持长时间运行的测试
})

executionApi.interceptors.response.use(
  response => response.data,
  error => {
    console.error('Execution API Error:', error)
    return Promise.reject(error)
  }
)

export const stepBatchApi = {
  // 从参数化测试执行选定步骤
  async executeStepsFromParameterized(testId, datasetId, stepIndexes, continueOnFailure = false) {
    return executionApi.post(`/executions/testcases/${testId}/steps`, {
      datasetId, stepIndexes, continueOnFailure
    })
  },

  // 执行单个步骤（从测试用例上下文）
  async executeStepFromTestCase(testId, stepIndex, datasetId) {
    return executionApi.post(`/executions/testcases/${testId}/steps/${stepIndex}`, { datasetId })
  },

  // 获取执行结果
  async getExecutionResult(executionId) {
    return executionApi.get(`/executions/${executionId}`)
  },

  // 获取正在运行的执行
  async getRunningExecutions() {
    return executionApi.get('/executions/running')
  },

  // 清理已完成的执行
  async cleanupCompletedExecutions() {
    return executionApi.delete('/executions/cleanup')
  }
}

// 独立步骤执行API
export const stepApi = {
  // 执行单个独立步骤
  async executeStep(request) {
    return executionApi.post('/steps/execute', request)
  },

  // 批量执行独立步骤
  async batchExecute(request) {
    return executionApi.post('/steps/batch', request)
  },

  // 异步批量执行独立步骤
  async batchExecuteAsync(request) {
    return executionApi.post('/steps/batch/async', request)
  },

  // 获取批次执行结果
  async getBatchResult(batchId) {
    return executionApi.get(`/steps/batch/${batchId}`)
  }
}