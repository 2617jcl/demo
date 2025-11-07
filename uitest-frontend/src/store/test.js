import { defineStore } from 'pinia'
import { testApi, stepBatchApi } from '@/api/test'
import { ElMessage } from 'element-plus'

export const useTestStore = defineStore('test', {
  state: () => ({
    testCases: [],
    currentTestCase: null,
    loading: false,
    executingTests: new Set(),
    executionResults: [],
    healthStatus: null
  }),

  getters: {
    getTestCaseById: (state) => (id) => {
      return state.testCases.find(test => test.id === id)
    },

    isTestExecuting: (state) => (testId) => {
      return state.executingTests.has(testId)
    },

    executionResultByTestId: (state) => (testId) => {
      return state.executionResults.find(result => result.parameterizedTestId === testId)
    }
  },

  actions: {
    // 健康检查
    async healthCheck() {
      try {
        const response = await testApi.healthCheck()
        this.healthStatus = response
        return response
      } catch (error) {
        console.error('Health check failed:', error)
        this.healthStatus = { status: 'error', message: '后端服务不可用' }
      }
    },

    // 获取所有测试用例
    async fetchTestCases() {
      this.loading = true
      try {
        const response = await testApi.getAllTestCases()
        this.testCases = response.testCases || []
        return response
      } catch (error) {
        // 只有在真正的网络错误或服务器错误时才显示错误消息
        if (error.response && (error.response.status >= 500 || error.response.status === 0)) {
          ElMessage.error('获取测试用例失败: ' + error.message)
        }
        throw error
      } finally {
        this.loading = false
      }
    },

    // 上传文档
    async uploadDocument(file) {
      this.loading = true
      try {
        const response = await testApi.uploadDocument(file)
        if (response.success) {
          this.testCases.push(response.parameterizedTest)
          ElMessage.success('文档上传成功')
          return response
        } else {
          throw new Error(response.error)
        }
      } catch (error) {
        ElMessage.error('文档上传失败: ' + error.message)
        throw error
      } finally {
        this.loading = false
      }
    },

    // 获取测试用例详情
    async fetchTestCase(testId) {
      this.loading = true
      try {
        const response = await testApi.getTestCase(testId)
        this.currentTestCase = response.testCase
        return response
      } catch (error) {
        ElMessage.error('获取测试详情失败: ' + error.message)
        throw error
      } finally {
        this.loading = false
      }
    },

    // 添加数据集
    async addDatasets(testId, tableData) {
      try {
        const response = await testApi.addDatasets(testId, tableData)
        if (response.success) {
          // 更新测试用例的数据集
          const testCase = this.getTestCaseById(testId)
          if (testCase) {
            testCase.datasets.push(...response.datasets)
          }
          ElMessage.success(`成功添加 ${response.count} 个测试数据集`)
          console.log("111")
          return response
        }
      } catch (error) {
        ElMessage.error('添加数据集失败: ' + error.message)
        throw error
      }
    },

    // 执行测试
    async executeTest(testId, stopOnFailure = true) {
      this.executingTests.add(testId)
      try {
        const response = await testApi.executeTest(testId, stopOnFailure)

        // 保存执行结果
        const resultIndex = this.executionResults.findIndex(
          r => r.parameterizedTestId === testId
        )
        if (resultIndex >= 0) {
          this.executionResults[resultIndex] = response.result
        } else {
          this.executionResults.push(response.result)
        }

        const summary = response.result.summary
        if (summary.failedDatasets > 0) {
          ElMessage.warning(
            `测试完成，成功 ${summary.passedDatasets}/${summary.totalDatasets}`
          )
        } else {
          ElMessage.success(
            `测试全部通过，共执行 ${summary.totalDatasets} 个数据集`
          )
        }

        return response
      } catch (error) {
        ElMessage.error('测试执行失败: ' + error.message)
        throw error
      } finally {
        this.executingTests.delete(testId)
      }
    },

    // 批量执行测试
    async batchExecute(testIds, stopOnFailure = false) {
      testIds.forEach(id => this.executingTests.add(id))

      try {
        const response = await testApi.batchExecute(testIds, stopOnFailure)

        // 保存所有执行结果
        response.results.forEach(result => {
          if (result.success && result.result) {
            this.executionResults.push(result.result)
          }
        })

        const successCount = response.results.filter(r => r.success).length
        ElMessage.success(`批量执行完成，成功 ${successCount}/${response.total}`)

        return response
      } catch (error) {
        ElMessage.error('批量执行失败: ' + error.message)
        throw error
      } finally {
        testIds.forEach(id => this.executingTests.delete(id))
      }
    },

    // 删除测试用例
    async deleteTestCase(testId) {
      try {
        const response = await testApi.deleteTestCase(testId)
        if (response.success) {
          // 从列表中移除
          this.testCases = this.testCases.filter(test => test.id !== testId)
          // 清理执行结果
          this.executionResults = this.executionResults.filter(
            result => result.parameterizedTestId !== testId
          )
          ElMessage.success('测试用例删除成功')
        }
        return response
      } catch (error) {
        ElMessage.error('删除失败: ' + error.message)
        throw error
      }
    },

    // 执行单个步骤
    async executeSingleStep(testId, step, datasetId) {
      try {
        const response = await testApi.executeSingleStep(testId, step, datasetId)
        return response
      } catch (error) {
        ElMessage.error('步骤执行失败: ' + error.message)
        throw error
      }
    },

    // 批量执行步骤
    async executeStepsBatch(request) {
      try {
        const response = await stepBatchApi.executeStepsBatch(request)
        return response
      } catch (error) {
        ElMessage.error('批量执行步骤失败: ' + error.message)
        throw error
      }
    },

    // 从参数化测试执行选定步骤
    async executeStepsFromParameterized(testId, datasetId, stepIndexes, continueOnFailure = false) {
      try {
        const response = await stepBatchApi.executeStepsFromParameterized({
          testId,
          datasetId,
          stepIndexes,
          continueOnFailure
        })
        return response
      } catch (error) {
        ElMessage.error('执行选定步骤失败: ' + error.message)
        throw error
      }
    },

    // 执行单个步骤（新API）
    async executeStep(request) {
      try {
        const response = await stepBatchApi.executeSingleStep(request)
        return response
      } catch (error) {
        ElMessage.error('步骤执行失败: ' + error.message)
        throw error
      }
    }
  }
})