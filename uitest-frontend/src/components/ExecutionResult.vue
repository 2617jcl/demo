<template>
  <div class="execution-result">
    <!-- 执行摘要 -->
    <el-alert
      :title="resultSummary"
      :type="summaryType"
      :closable="false"
      show-icon
      style="margin-bottom: 20px"
    >
      <template #default>
        <div class="summary-stats">
          <el-statistic
            title="总数据集"
            :value="result.summary.totalDatasets"
            style="margin-right: 40px"
          />
          <el-statistic
            title="成功"
            :value="result.summary.passedDatasets"
            value-style="color: #67c23a"
            style="margin-right: 40px"
          />
          <el-statistic
            title="失败"
            :value="result.summary.failedDatasets"
            value-style="color: #f56c6c"
          />
        </div>
      </template>
    </el-alert>

    <!-- 执行时间 -->
    <el-descriptions :column="3" border style="margin-bottom: 20px">
      <el-descriptions-item label="测试名称">
        {{ result.testName }}
      </el-descriptions-item>
      <el-descriptions-item label="成功率">
        <el-progress
          :percentage="result.summary.successRate"
          :color="getProgressColor(result.summary.successRate)"
          :stroke-width="20"
        />
      </el-descriptions-item>
      <el-descriptions-item label="执行时间">
        {{ formatDateTime(result.timestamp) }}
      </el-descriptions-item>
    </el-descriptions>

    <!-- 数据集执行结果 -->
    <el-tabs v-model="activeTab">
      <el-tab-pane label="数据集执行结果" name="datasets">
        <el-table
          :data="result.results"
          stripe
          :default-expand-all="true"
        >
          <el-table-column type="expand">
            <template #default="{ row }">
              <div class="step-details">
                <h4>步骤执行详情：</h4>
                <el-table
                  :data="row.results"
                  size="small"
                  style="margin: 10px 0"
                >
                  <el-table-column type="index" label="序号" width="60" />
                  <el-table-column prop="step" label="步骤描述" min-width="200" />
                  <el-table-column prop="method" label="执行方法" width="120" />
                  <el-table-column prop="status" label="状态" width="100">
                    <template #default="{ row: step }">
                      <el-tag
                        :type="step.status === 'SUCCESS' ? 'success' : 'danger'"
                        size="small"
                      >
                        {{ step.status }}
                      </el-tag>
                    </template>
                  </el-table-column>
                  <el-table-column prop="duration" label="耗时" width="100">
                    <template #default="{ row: step }">
                      {{ step.duration }}ms
                    </template>
                  </el-table-column>
                  <el-table-column prop="error" label="错误信息" min-width="250">
                    <template #default="{ row: step }">
                      <span v-if="step.error" class="error-text">
                        {{ step.error }}
                      </span>
                    </template>
                  </el-table-column>
                </el-table>
              </div>
            </template>
          </el-table-column>

          <el-table-column label="数据集" min-width="200">
            <template #default="{ row }">
              <div class="dataset-info">
                <div class="dataset-name">{{ row.datasetName }}</div>
                <div class="dataset-id">ID: {{ row.datasetId }}</div>
              </div>
            </template>
          </el-table-column>

          <el-table-column label="执行状态" width="120">
            <template #default="{ row }">
              <el-tag
                :type="row.status === 'SUCCESS' ? 'success' : 'danger'"
              >
                {{ row.status }}
              </el-tag>
            </template>
          </el-table-column>

          <el-table-column label="通过/失败" width="150">
            <template #default="{ row }">
              <span class="step-count">
                <span style="color: #67c23a">{{ row.summary?.passed || 0 }}</span>
                /
                <span style="color: #f56c6c">{{ row.summary?.failed || 0 }}</span>
              </span>
            </template>
          </el-table-column>

          <el-table-column label="耗时" width="120">
            <template #default="{ row }">
              {{ formatDuration(row.duration) }}
            </template>
          </el-table-column>

          <el-table-column label="操作" width="150">
            <template #default="{ row }">
              <el-button
                v-if="row.htmlReportPath"
                size="small"
                type="primary"
                link
                @click="openReport(row.htmlReportPath)"
              >
                查看报告
              </el-button>
              <el-button
                v-if="row.screenshotDir"
                size="small"
                type="success"
                link
                @click="openScreenshots(row.screenshotDir)"
              >
                查看截图
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="失败步骤详情" name="failures">
        <el-timeline>
          <el-timeline-item
            v-for="(failure, index) in allFailures"
            :key="index"
            :type="'danger'"
            :hollow="true"
          >
            <el-card class="failure-card">
              <template #header>
                <div class="failure-header">
                  <span class="failure-title">
                    {{ failure.datasetName }} - 步骤 {{ failure.documentRowIndex + 1 }}
                  </span>
                  <el-tag type="danger" size="small">失败</el-tag>
                </div>
              </template>

              <div class="failure-content">
                <p><strong>原始描述：</strong>{{ failure.originalDescription }}</p>
                <p><strong>操作类型：</strong>{{ failure.action }}</p>
                <p><strong>目标元素：</strong>{{ failure.target }}</p>
                <p v-if="failure.value"><strong>输入值：</strong>{{ failure.value }}</p>
                <p class="error-message">
                  <strong>错误信息：</strong>
                  <el-text type="danger">{{ failure.errorMessage }}</el-text>
                </p>
                <p v-if="failure.suggestedFix" class="suggested-fix">
                  <strong>修复建议：</strong>
                  <el-text type="warning">{{ failure.suggestedFix }}</el-text>
                </p>

                <div v-if="failure.screenshotPath" class="failure-actions">
                  <el-button
                    size="small"
                    type="primary"
                    @click="viewScreenshot(failure.screenshotPath)"
                  >
                    查看失败截图
                  </el-button>
                </div>
              </div>
            </el-card>
          </el-timeline-item>
        </el-timeline>

        <div v-if="!allFailures.length" class="no-failures">
          <el-empty description="没有失败的步骤！" />
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'

const props = defineProps({
  result: {
    type: Object,
    required: true
  }
})

const activeTab = ref('datasets')

// 计算属性
const resultSummary = computed(() => {
  const summary = props.result.summary
  if (summary.failedDatasets === 0) {
    return '测试全部通过'
  } else if (summary.passedDatasets === 0) {
    return '测试全部失败'
  } else {
    return `测试部分通过 (${summary.passedDatasets}/${summary.totalDatasets})`
  }
})

const summaryType = computed(() => {
  const summary = props.result.summary
  if (summary.failedDatasets === 0) return 'success'
  if (summary.passedDatasets === 0) return 'error'
  return 'warning'
})

const allFailures = computed(() => {
  const failures = []
  props.result.results.forEach(result => {
    if (result.failedSteps && result.failedSteps.length) {
      result.failedSteps.forEach(step => {
        failures.push({
          ...step,
          datasetName: result.datasetName
        })
      })
    }
  })
  return failures
})

// 方法
const getProgressColor = (percentage) => {
  if (percentage === 100) return '#67c23a'
  if (percentage >= 80) return '#e6a23c'
  return '#f56c6c'
}

const formatDuration = (ms) => {
  if (ms < 1000) return `${ms}ms`
  return `${(ms / 1000).toFixed(2)}s`
}

const formatDateTime = (timestamp) => {
  if (!timestamp) return '-'
  const date = new Date(timestamp)
  return date.toLocaleString('zh-CN')
}

const openReport = (path) => {
  // 转换文件路径为可访问的URL
  const reportUrl = `file://${path}`
  window.open(reportUrl, '_blank')
}

const openScreenshots = (dir) => {
  // 打开截图目录
  const screenshotUrl = `file://${dir}`
  window.open(screenshotUrl, '_blank')
}

const viewScreenshot = (path) => {
  // 查看单个截图
  const imageUrl = `file://${path}`
  window.open(imageUrl, '_blank')
}
</script>

<style scoped>
.execution-result {
  padding: 10px;
}

.summary-stats {
  display: flex;
  align-items: center;
  margin-top: 10px;
}

.dataset-info {
  line-height: 1.4;
}

.dataset-name {
  font-weight: 500;
  color: #303133;
}

.dataset-id {
  font-size: 12px;
  color: #909399;
}

.step-count {
  font-weight: 500;
  font-size: 16px;
}

.step-details {
  padding: 10px 20px;
  background-color: #f5f7fa;
  border-radius: 4px;
}

.error-text {
  color: #f56c6c;
  font-size: 12px;
}

.failure-card {
  margin-bottom: 10px;
}

.failure-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.failure-title {
  font-weight: 500;
}

.failure-content {
  line-height: 1.6;
}

.failure-content p {
  margin: 8px 0;
}

.error-message {
  background-color: #fef0f0;
  padding: 10px;
  border-radius: 4px;
  border-left: 3px solid #f56c6c;
}

.suggested-fix {
  background-color: #fdf6ec;
  padding: 10px;
  border-radius: 4px;
  border-left: 3px solid #e6a23c;
}

.failure-actions {
  margin-top: 10px;
}

.no-failures {
  padding: 40px 0;
  text-align: center;
}
</style>