<template>
  <div class="test-management">
    <!-- 头部操作栏 -->
    <div class="header-actions">
      <el-upload
        ref="uploadRef"
        :auto-upload="false"
        :on-change="handleFileChange"
        :show-file-list="false"
        accept=".docx"
      >
        <el-button type="primary" icon="Upload">
          上传Word文档
        </el-button>
      </el-upload>

      <el-button
        type="success"
        icon="VideoPlay"
        :disabled="!selectedTests.length"
        @click="handleBatchExecute"
      >
        批量执行 ({{ selectedTests.length }})
      </el-button>

      <el-button
        type="danger"
        icon="Delete"
        :disabled="!selectedTests.length"
        @click="handleBatchDelete"
      >
        批量删除
      </el-button>

      <el-button icon="Refresh" @click="refreshList">
        刷新
      </el-button>
    </div>

    <!-- 健康状态指示器 -->
    <el-alert
      v-if="healthStatus && healthStatus.status !== 'ok'"
      :title="healthStatus.message || '后端服务不可用'"
      type="error"
      :closable="false"
      style="margin-bottom: 20px"
    />

    <!-- 测试用例列表 -->
    <el-table
      v-loading="loading"
      :data="testCases"
      @selection-change="handleSelectionChange"
      stripe
      style="margin-top: 20px"
    >
      <el-table-column type="selection" width="55" />

      <el-table-column prop="name" label="测试名称" min-width="200">
        <template #default="{ row }">
          <router-link
            :to="`/testcases/${row.id}`"
            class="test-link"
          >
            {{ row.name }}
          </router-link>
        </template>
      </el-table-column>

      <el-table-column prop="targetURL" label="目标URL" min-width="250">
        <template #default="{ row }">
          <el-tooltip :content="row.targetURL" placement="top">
            <span class="url-text">{{ row.targetURL }}</span>
          </el-tooltip>
        </template>
      </el-table-column>

      <el-table-column label="数据集" width="120">
        <template #default="{ row }">
          <el-badge :value="row.datasets?.length || 0" type="primary">
            <el-icon><DataBoard /></el-icon>
          </el-badge>
        </template>
      </el-table-column>

      <el-table-column label="执行状态" width="120">
        <template #default="{ row }">
          <el-tag
            v-if="isTestExecuting(row.id)"
            type="warning"
          >
            执行中
          </el-tag>
          <el-tag
            v-else-if="getLastExecutionResult(row.id)"
            :type="getResultType(getLastExecutionResult(row.id))"
          >
            {{ getResultStatus(getLastExecutionResult(row.id)) }}
          </el-tag>
          <el-tag v-else type="info">未执行</el-tag>
        </template>
      </el-table-column>

      <el-table-column prop="createTime" label="创建时间" width="180">
        <template #default="{ row }">
          {{ formatDateTime(row.createTime) }}
        </template>
      </el-table-column>

      <el-table-column label="操作" width="300" fixed="right">
        <template #default="{ row }">
          <el-button
            size="small"
            type="primary"
            link
            @click="viewTestCase(row)"
          >
            查看
          </el-button>
          <el-button
            size="small"
            type="success"
            link
            :loading="isTestExecuting(row.id)"
            @click="handleExecute(row)"
          >
            执行
          </el-button>
          <el-button
            size="small"
            type="warning"
            link
            @click="editTestCase(row)"
          >
            编辑
          </el-button>
          <el-popconfirm
            title="确定删除这个测试用例吗？"
            @confirm="handleDelete(row)"
          >
            <template #reference>
              <el-button
                size="small"
                type="danger"
                link
              >
                删除
              </el-button>
            </template>
          </el-popconfirm>
        </template>
      </el-table-column>
    </el-table>

    <!-- 测试用例详情对话框 -->
    <el-dialog
      v-model="showDetailDialog"
      :title="currentTestCase?.name"
      width="80%"
      destroy-on-close
    >
      <TestCaseDetail
        v-if="currentTestCase"
        :test-case="currentTestCase"
        @refresh="refreshList"
      />
    </el-dialog>

    <!-- 执行结果对话框 -->
    <el-dialog
      v-model="showResultDialog"
      title="测试执行结果"
      width="70%"
      destroy-on-close
    >
      <ExecutionResult
        v-if="currentResult"
        :result="currentResult"
      />
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useTestStore } from '@/store/test'
import { ElMessage, ElMessageBox } from 'element-plus'
import TestCaseDetail from '@/components/TestCaseDetail.vue'
import ExecutionResult from '@/components/ExecutionResult.vue'

const router = useRouter()
const testStore = useTestStore()

// 响应式数据
const uploadRef = ref()
const selectedTests = ref([])
const showDetailDialog = ref(false)
const showResultDialog = ref(false)
const currentTestCase = ref(null)
const currentResult = ref(null)

// 计算属性
const loading = computed(() => testStore.loading)
const testCases = computed(() => testStore.testCases)
const healthStatus = computed(() => testStore.healthStatus)
const isTestExecuting = (testId) => testStore.isTestExecuting(testId)
const getLastExecutionResult = (testId) => testStore.executionResultByTestId(testId)

// 方法
const refreshList = async () => {
  await testStore.fetchTestCases()
}

const handleFileChange = async (file) => {
  try {
    await testStore.uploadDocument(file.raw)
    refreshList()
  } catch (error) {
    console.error('Upload failed:', error)
  }
}

const handleSelectionChange = (selection) => {
  selectedTests.value = selection
}

const viewTestCase = async (testCase) => {
  router.push(`/testcases/${testCase.id}`)
}

const editTestCase = (testCase) => {
  viewTestCase(testCase)
}

const handleExecute = async (testCase) => {
  try {
    const response = await testStore.executeTest(testCase.id)
    currentResult.value = response.result
    showResultDialog.value = true
  } catch (error) {
    console.error('Execute failed:', error)
  }
}

const handleBatchExecute = async () => {
  try {
    await ElMessageBox.confirm(
      `确定要执行选中的 ${selectedTests.value.length} 个测试用例吗？`,
      '批量执行',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    const testIds = selectedTests.value.map(t => t.id)
    await testStore.batchExecute(testIds)
    refreshList()
  } catch (error) {
    // 用户取消或执行失败
  }
}

const handleBatchDelete = async () => {
  try {
    await ElMessageBox.confirm(
      `确定要删除选中的 ${selectedTests.value.length} 个测试用例吗？`,
      '批量删除',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    for (const test of selectedTests.value) {
      await testStore.deleteTestCase(test.id)
    }
    refreshList()
  } catch (error) {
    // 用户取消或删除失败
  }
}

const handleDelete = async (testCase) => {
  try {
    await testStore.deleteTestCase(testCase.id)
    refreshList()
  } catch (error) {
    console.error('Delete failed:', error)
  }
}

const getResultType = (result) => {
  const successRate = result.summary?.successRate || 0
  if (successRate === 100) return 'success'
  if (successRate >= 80) return 'warning'
  return 'danger'
}

const getResultStatus = (result) => {
  const summary = result.summary
  if (summary.failedDatasets === 0) return '全部通过'
  return `${summary.passedDatasets}/${summary.totalDatasets}`
}

const formatDateTime = (dateTime) => {
  if (!dateTime) return '-'
  const date = new Date(dateTime)
  return date.toLocaleString('zh-CN')
}

// 生命周期
onMounted(async () => {
  // 先进行健康检查
  await testStore.healthCheck()
  // 然后刷新列表
  refreshList()
})
</script>

<style scoped>
.test-management {
  padding: 20px;
}

.header-actions {
  display: flex;
  gap: 10px;
  margin-bottom: 20px;
}

.test-link {
  color: #409eff;
  text-decoration: none;
}

.test-link:hover {
  text-decoration: underline;
}

.url-text {
  display: inline-block;
  max-width: 250px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>