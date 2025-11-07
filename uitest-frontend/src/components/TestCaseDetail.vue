<template>
  <div class="test-case-detail">
    <div v-if="loading" class="loading-container">
      <el-skeleton :rows="10" animated />
    </div>

    <div v-else-if="testCase">
      <!-- 基本信息 -->
      <el-descriptions :column="2" border>
        <el-descriptions-item label="测试名称">
          {{ testCase.name }}
        </el-descriptions-item>
        <el-descriptions-item label="目标URL">
          <el-link :href="testCase.targetURL" target="_blank" type="primary">
            {{ testCase.targetURL }}
          </el-link>
        </el-descriptions-item>
        <el-descriptions-item label="步骤数量">
          {{ testCase.templateSteps?.length || 0 }}
        </el-descriptions-item>
        <el-descriptions-item label="数据集数量">
          {{ testCase.datasets?.length || 0 }}
        </el-descriptions-item>
        <el-descriptions-item label="创建时间" :span="2">
          {{ formatDateTime(testCase.createTime) }}
        </el-descriptions-item>
        <el-descriptions-item label="描述" :span="2">
          {{ testCase.description || '暂无描述' }}
        </el-descriptions-item>
      </el-descriptions>

      <!-- 操作按钮 -->
      <div class="action-buttons" style="margin: 20px 0">
        <el-button
          type="primary"
          icon="Plus"
          @click="showAddDatasetDialog = true"
        >
          添加数据集
        </el-button>
        <el-button
          type="success"
          icon="VideoPlay"
          :loading="executing"
          @click="executeTest"
        >
          执行测试
        </el-button>
      </div>

      <!-- 测试步骤 -->
      <el-card header="测试步骤模板" style="margin-bottom: 20px">
        <template #header>
          <div style="display: flex; justify-content: space-between; align-items: center;">
            <span>
              <el-icon><Operation /></el-icon>
              测试步骤模板（含参数占位符）
              <el-tooltip placement="top">
                <template #content>
                  ${变量名} 是参数占位符，执行时会被数据集中的实际值替换
                </template>
                <el-icon style="margin-left: 5px; color: #909399;"><QuestionFilled /></el-icon>
              </el-tooltip>
            </span>
            <div>
              <el-button
                size="small"
                type="primary"
                icon="VideoPlay"
                @click="executeAllSteps"
                :loading="executing"
              >
                执行所有步骤
              </el-button>
            </div>
          </div>
        </template>

        <el-table
          :data="testCase.templateSteps"
          stripe
          @selection-change="handleStepSelection"
        >
          <el-table-column type="selection" width="55" />
          <el-table-column type="index" label="序号" width="60" />

          <el-table-column prop="action" label="操作类型" width="120">
            <template #default="{ row }">
              <el-tag :type="getActionTypeColor(row.action)">
                {{ getActionText(row.action) }}
              </el-tag>
            </template>
          </el-table-column>

          <el-table-column prop="target" label="目标元素" min-width="200">
            <template #default="{ row }">
              <span class="step-content">
                {{ row.target }}
                <el-tag v-if="hasPlaceholder(row.target)" type="warning" size="small" style="margin-left: 5px;">
                  含参数
                </el-tag>
              </span>
            </template>
          </el-table-column>

          <el-table-column prop="value" label="输入值" width="200">
            <template #default="{ row }">
              <span v-if="row.value" class="value-text">
                {{ row.value }}
                <el-tag v-if="hasPlaceholder(row.value)" type="warning" size="small" style="margin-left: 5px;">
                  含参数
                </el-tag>
              </span>
              <span v-else class="no-value">-</span>
            </template>
          </el-table-column>

          <el-table-column prop="stepDescription" label="步骤描述" min-width="250" />

          <el-table-column label="执行状态" width="100">
            <template #default="{ row, $index }">
              <el-tag
                :type="getStepStatus(row, $index)"
                size="small"
                v-if="stepResults[$index]"
              >
                {{ getStepStatusText(row, $index) }}
              </el-tag>
              <span v-else style="color: #c0c4cc;">未执行</span>
            </template>
          </el-table-column>

          <el-table-column label="操作" width="200" fixed="right">
            <template #default="{ row, $index }">
              <el-button
                size="small"
                type="success"
                link
                :loading="executingStep === $index"
                @click="executeSingleStep(row, $index)"
              >
                执行此步
              </el-button>
              <el-button
                size="small"
                type="primary"
                link
                @click="showStepPreview(row)"
              >
                预览
              </el-button>
            </template>
          </el-table-column>
        </el-table>

        <!-- 步骤批量操作 -->
        <div v-if="selectedSteps.length > 0" style="margin-top: 15px;">
          <el-alert type="info" :closable="false">
            <template #default>
              已选择 {{ selectedSteps.length }} 个步骤
              <el-button
                type="primary"
                size="small"
                style="margin-left: 20px;"
                @click="executeSelectedSteps"
                :loading="executing"
              >
                执行选中步骤
              </el-button>
            </template>
          </el-alert>
        </div>
      </el-card>

      <!-- 数据集管理 -->
      <el-card header="测试数据集（为参数占位符提供实际值）" style="margin-bottom: 20px;">
        <template #header>
          <div style="display: flex; justify-content: space-between; align-items: center;">
            <span>
              <el-icon><DataBoard /></el-icon>
              测试数据集
              <el-tooltip placement="top">
                <template #content>
                  数据集中的值会替换步骤中的占位符，如 ${username} → admin
                </template>
                <el-icon style="margin-left: 5px; color: #909399;"><QuestionFilled /></el-icon>
              </el-tooltip>
            </span>
            <span style="color: #909399; font-size: 14px;">
              {{ testCase.datasets?.length || 0 }} 个数据集
            </span>
          </div>
        </template>

        <el-empty v-if="!testCase.datasets || testCase.datasets.length === 0" description="暂无数据集">
          <el-button type="primary" @click="showAddDatasetDialog = true">添加第一个数据集</el-button>
          <div style="margin-top: 10px; font-size: 13px; color: #909399;">
            <p>💡 小贴士：</p>
            <p>1. 数据集用于参数化测试，避免重复编写测试步骤</p>
            <p>2. 可以添加多组数据，系统会用每组数据执行一遍测试</p>
            <p>3. 没有数据集也可以执行测试（使用占位符作为原值）</p>
          </div>
        </el-empty>

        <el-table v-else :data="testCase.datasets" stripe>
          <el-table-column type="index" label="序号" width="60" />
          <el-table-column prop="name" label="数据集名称" min-width="150" />
          <el-table-column prop="description" label="描述" min-width="200" />
          <el-table-column label="参数" min-width="300">
            <template #default="{ row }">
              <div class="parameters">
                <el-tag
                  v-for="(value, key) in row.parameters"
                  :key="key"
                  size="small"
                  style="margin: 2px"
                >
                  {{ key }}: {{ value }}
                </el-tag>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="row.active ? 'success' : 'info'">
                {{ row.active ? '启用' : '禁用' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="200" fixed="right">
            <template #default="{ row, $index }">
              <el-button
                size="small"
                type="primary"
                link
                @click="editDataset(row, $index)"
              >
                编辑
              </el-button>
              <el-switch
                v-model="row.active"
                @change="updateDatasetStatus(row)"
                style="margin: 0 10px"
              />
              <el-popconfirm
                title="确定删除这个数据集吗？"
                @confirm="deleteDataset(row.id, $index)"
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
      </el-card>
    </div>

    <!-- 添加数据集对话框 -->
    <el-dialog
      v-model="showAddDatasetDialog"
      title="添加测试数据集"
      width="60%"
    >
      <div class="add-dataset-content">
        <el-tabs v-model="activeTab">
          <!-- 表格方式添加 -->
          <el-tab-pane label="表格批量添加" name="table">
            <div class="table-input">
              <p style="margin-bottom: 10px">
                请粘贴表格数据（支持从Excel复制），格式：第一行为参数名，后续行为数据
              </p>
              <el-input
                v-model="tableDataInput"
                type="textarea"
                :rows="10"
                placeholder="示例：
username	password	expected
admin		123456	登录成功
test		wrong		密码错误
empty			用户名为空"
              />
              <el-button
                type="primary"
                style="margin-top: 10px"
                @click="parseTableData"
              >
                解析数据
              </el-button>
            </div>

            <!-- 解析结果预览 -->
            <div v-if="parsedData.length" class="parsed-preview">
              <h4>解析结果预览：</h4>
              <el-table :data="parsedData" border max-height="300">
                <el-table-column
                  v-for="col in parsedColumns"
                  :key="col"
                  :prop="col"
                  :label="col"
                />
              </el-table>
              <div style="margin-top: 10px">
                <el-button
                  type="success"
                  @click="confirmAddDatasets"
                >
                  确认添加 {{ parsedData.length }} 条数据
                </el-button>
              </div>
            </div>
          </el-tab-pane>

          <!-- 手动添加 -->
          <el-tab-pane label="手动添加" name="manual">
            <el-form :model="newDataset" label-width="100px">
              <el-form-item label="数据集名称">
                <el-input v-model="newDataset.name" />
              </el-form-item>
              <el-form-item label="描述">
                <el-input v-model="newDataset.description" />
              </el-form-item>
              <el-form-item label="参数">
                <div
                  v-for="(param, index) in newDataset.parametersList"
                  :key="index"
                  class="param-item"
                >
                  <el-input
                    v-model="param.key"
                    placeholder="参数名"
                    style="width: 200px; margin-right: 10px"
                  />
                  <el-input
                    v-model="param.value"
                    placeholder="参数值"
                    style="width: 200px; margin-right: 10px"
                  />
                  <el-button
                    type="danger"
                    icon="Delete"
                    circle
                    size="small"
                    @click="removeParameter(index)"
                  />
                </div>
                <el-button
                  type="primary"
                  icon="Plus"
                  @click="addParameter"
                  style="margin-top: 10px"
                >
                  添加参数
                </el-button>
              </el-form-item>
              <el-form-item>
                <el-button
                  type="success"
                  @click="confirmAddManualDataset"
                >
                  添加数据集
                </el-button>
              </el-form-item>
            </el-form>
          </el-tab-pane>
        </el-tabs>
      </div>
    </el-dialog>

    <!-- 编辑数据集对话框 -->
    <el-dialog
      v-model="showEditDatasetDialog"
      title="编辑数据集"
      width="50%"
    >
      <el-form :model="editingDataset" label-width="100px">
        <el-form-item label="数据集名称">
          <el-input v-model="editingDataset.name" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="editingDataset.description" />
        </el-form-item>
        <el-form-item label="参数">
          <div
            v-for="(param, index) in editingDataset.parametersList"
            :key="index"
            class="param-item"
          >
            <el-input
              v-model="param.key"
              placeholder="参数名"
              style="width: 200px; margin-right: 10px"
            />
            <el-input
              v-model="param.value"
              placeholder="参数值"
              style="width: 200px; margin-right: 10px"
            />
            <el-button
              type="danger"
              icon="Delete"
              circle
              size="small"
              @click="removeParameter(index, 'edit')"
            />
          </div>
          <el-button
            type="primary"
            icon="Plus"
            @click="addParameter('edit')"
            style="margin-top: 10px"
          >
            添加参数
          </el-button>
        </el-form-item>
        <el-form-item>
          <el-button
            type="success"
            @click="confirmEditDataset"
          >
            保存修改
          </el-button>
        </el-form-item>
      </el-form>
    </el-dialog>

    <!-- 步骤预览对话框 -->
    <el-dialog
      v-model="showPreviewDialog"
      title="步骤预览"
      width="50%"
    >
      <div v-if="previewStep" class="step-preview">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="操作类型">
            <el-tag :type="getActionTypeColor(previewStep.action)">
              {{ getActionText(previewStep.action) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="目标元素">
            {{ previewStep.target }}
          </el-descriptions-item>
          <el-descriptions-item label="输入值" v-if="previewStep.value">
            {{ previewStep.value }}
          </el-descriptions-item>
          <el-descriptions-item label="步骤描述">
            {{ previewStep.stepDescription || '无描述' }}
          </el-descriptions-item>
        </el-descriptions>

        <div v-if="currentDataset" style="margin-top: 20px;">
          <h4>使用数据集：{{ currentDataset.name }}</h4>
          <el-descriptions :column="1" border style="margin-top: 10px;">
            <el-descriptions-item
              v-for="(value, key) in currentDataset.parameters"
              :key="key"
              :label="key"
            >
              {{ value }}
            </el-descriptions-item>
          </el-descriptions>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { useTestStore } from '@/store/test'
import { ElMessage } from 'element-plus'

const route = useRoute()
const testStore = useTestStore()

// 响应式数据
const executing = ref(false)
const executingStep = ref(-1)
const showAddDatasetDialog = ref(false)
const showEditDatasetDialog = ref(false)
const showPreviewDialog = ref(false)
const activeTab = ref('table')
const tableDataInput = ref('')
const parsedData = ref([])
const parsedColumns = ref([])
const currentEditIndex = ref(-1)
const selectedSteps = ref([])
const currentDataset = ref(null)
const stepResults = ref({})
const previewStep = ref(null)

// 计算属性
const loading = computed(() => testStore.loading)
const testCase = computed(() => testStore.currentTestCase)

// 新数据集
const newDataset = ref({
  name: '',
  description: '',
  parametersList: [{ key: '', value: '' }]
})

// 编辑中的数据集
const editingDataset = ref({
  id: '',
  name: '',
  description: '',
  parametersList: [],
  parameters: {}
})

// 方法
const getActionTypeColor = (action) => {
  const colors = {
    aiTap: 'primary',
    aiInput: 'success',
    aiAction: 'warning',
    wait: 'info'
  }
  return colors[action] || 'info'
}

const getActionText = (action) => {
  const texts = {
    aiTap: '点击',
    aiInput: '输入',
    aiAction: '操作',
    wait: '等待'
  }
  return texts[action] || action
}

const hasPlaceholder = (text) => {
  if (!text) return false
  return /\$\{[^}]+\}/.test(text)
}

const getStepStatus = (row, index) => {
  const result = stepResults.value[index]
  if (!result) return ''
  if (result.status === 'SUCCESS') return 'success'
  if (result.status === 'FAIL') return 'danger'
  return 'warning'
}

const getStepStatusText = (row, index) => {
  const result = stepResults.value[index]
  if (!result) return '未执行'
  if (result.status === 'SUCCESS') return '成功'
  if (result.status === 'FAIL') return '失败'
  return '执行中'
}

// 步骤选择处理
const handleStepSelection = (selection) => {
  selectedSteps.value = selection
}

// 执行单个步骤
const executeSingleStep = async (step, index) => {
  // 选择数据集
  if (testCase.value.datasets && testCase.value.datasets.length > 0) {
    const datasets = testCase.value.datasets.filter(d => d.active)
    if (datasets.length === 0) {
      ElMessage.warning('没有启用的数据集')
      return
    }
    if (datasets.length === 1) {
      currentDataset.value = datasets[0]
    } else {
      // 如果有多个数据集，选择第一个
      currentDataset.value = datasets[0]
      ElMessage.info(`使用数据集: ${currentDataset.value.name}`)
    }
  }

  executingStep.value = index
  try {
    // 替换占位符
    const actualStep = replacePlaceholders(step, currentDataset.value?.parameters || {})

    // 调用后端API执行单个步骤
    const result = await testStore.executeSingleStep(
      testCase.value.id,
      actualStep,
      currentDataset.value?.id
    )

    stepResults.value[index] = result
    ElMessage.success(`步骤 "${getActionText(step.action)}: ${step.target}" 执行成功`)
  } catch (error) {
    stepResults.value[index] = { status: 'FAIL', error: error.message }
    ElMessage.error(`步骤执行失败: ${error.message}`)
  } finally {
    executingStep.value = -1
  }
}

// 执行选中的步骤
const executeSelectedSteps = async () => {
  if (selectedSteps.value.length === 0) {
    ElMessage.warning('请先选择要执行的步骤')
    return
  }

  // 选择数据集
  if (testCase.value.datasets && testCase.value.datasets.length > 0) {
    const datasets = testCase.value.datasets.filter(d => d.active)
    if (datasets.length === 0) {
      ElMessage.warning('没有启用的数据集')
      return
    }
    currentDataset.value = datasets[0]
    ElMessage.info(`使用数据集: ${currentDataset.value.name}`)
  }

  executing.value = true
  try {
    for (let i = 0; i < selectedSteps.value.length; i++) {
      const step = selectedSteps.value[i]
      const index = testCase.value.templateSteps.indexOf(step)

      stepResults.value[index] = { status: 'RUNNING' }

      const actualStep = replacePlaceholders(step, currentDataset.value?.parameters || {})

      try {
        const result = await testStore.executeSingleStep(
          testCase.value.id,
          actualStep,
          currentDataset.value?.id
        )
        stepResults.value[index] = result
      } catch (error) {
        stepResults.value[index] = { status: 'FAIL', error: error.message }
      }

      // 步骤间短暂等待
      if (i < selectedSteps.value.length - 1) {
        await new Promise(resolve => setTimeout(resolve, 500))
      }
    }

    ElMessage.success(`执行完成 ${selectedSteps.value.length} 个步骤`)
  } finally {
    executing.value = false
  }
}

// 执行所有步骤
const executeAllSteps = async () => {
  await executeSelectedSteps()
  selectedSteps.value = []
}

// 预览步骤
const showStepPreview = (step) => {
  previewStep.value = step
  showPreviewDialog.value = true
}

// 替换占位符
const replacePlaceholders = (step, parameters) => {
  const result = { ...step }

  if (step.target && parameters) {
    result.target = step.target.replace(/\$\{([^}]+)\}/g, (match, key) => {
      return parameters[key] || match
    })
  }

  if (step.value && parameters) {
    result.value = step.value.replace(/\$\{([^}]+)\}/g, (match, key) => {
      return parameters[key] || match
    })
  }

  return result
}

const executeTest = async () => {
  executing.value = true
  try {
    await testStore.executeTest(testCase.value.id)
  } catch (error) {
    console.error('Execute failed:', error)
  } finally {
    executing.value = false
  }
}

// 解析表格数据
const parseTableData = () => {
  try {
    const lines = tableDataInput.value.trim().split('\n')
    if (lines.length < 2) {
      ElMessage.warning('请至少包含表头和一行数据')
      return
    }

    // 解析表头
    const headers = lines[0].split(/\t|,/).map(h => h.trim())
    parsedColumns.value = headers

    // 解析数据行
    const data = []
    for (let i = 1; i < lines.length; i++) {
      const values = lines[i].split(/\t|,/).map(v => v.trim())
      if (values.length === headers.length) {
        const row = {}
        headers.forEach((header, index) => {
          row[header] = values[index]
        })
        data.push(row)
      }
    }

    parsedData.value = data
    ElMessage.success(`成功解析 ${data.length} 条数据`)
  } catch (error) {
    ElMessage.error('数据解析失败：' + error.message)
  }
}

// 确认添加数据集
const confirmAddDatasets = async () => {
  try {
    await testStore.addDatasets(testCase.value.id, parsedData.value)
    showAddDatasetDialog.value = false
    tableDataInput.value = ''
    parsedData.value = []
    await testStore.fetchTestCase(testCase.value.id)
  } catch (error) {
    console.error('Add datasets failed:', error)
  }
}

// 添加参数
const addParameter = (type = 'new') => {
  if (type === 'new') {
    newDataset.value.parametersList.push({ key: '', value: '' })
  } else {
    editingDataset.value.parametersList.push({ key: '', value: '' })
  }
}

// 删除参数
const removeParameter = (index, type = 'new') => {
  if (type === 'new') {
    newDataset.value.parametersList.splice(index, 1)
  } else {
    editingDataset.value.parametersList.splice(index, 1)
  }
}

// 确认手动添加数据集
const confirmAddManualDataset = async () => {
  try {
    const parameters = {}
    newDataset.value.parametersList.forEach(param => {
      if (param.key && param.value) {
        parameters[param.key] = param.value
      }
    })

    const dataset = {
      name: newDataset.value.name || `数据集 ${testCase.value.datasets.length + 1}`,
      description: newDataset.value.description,
      parameters
    }

    await testStore.addDatasets(testCase.value.id, [dataset])
    showAddDatasetDialog.value = false
    newDataset.value = {
      name: '',
      description: '',
      parametersList: [{ key: '', value: '' }]
    }
    await testStore.fetchTestCase(testCase.value.id)
  } catch (error) {
    console.error('Add dataset failed:', error)
  }
}

// 编辑数据集
const editDataset = (dataset, index) => {
  currentEditIndex.value = index
  editingDataset.value = {
    id: dataset.id,
    name: dataset.name,
    description: dataset.description,
    parametersList: Object.entries(dataset.parameters || {}).map(([key, value]) => ({
      key,
      value: String(value)
    })),
    parameters: { ...dataset.parameters }
  }
  showEditDatasetDialog.value = true
}

// 确认编辑数据集
const confirmEditDataset = async () => {
  try {
    const parameters = {}
    editingDataset.value.parametersList.forEach(param => {
      if (param.key && param.value) {
        parameters[param.key] = param.value
      }
    })

    const dataset = {
      name: editingDataset.value.name,
      description: editingDataset.value.description,
      parameters,
      active: true
    }

    await testStore.updateDataset(editingDataset.value.id, dataset)
    showEditDatasetDialog.value = false
    await testStore.fetchTestCase(testCase.value.id)
  } catch (error) {
    console.error('Update dataset failed:', error)
  }
}

// 更新数据集状态
const updateDatasetStatus = async (dataset) => {
  try {
    await testStore.updateDataset(dataset.id, {
      ...dataset,
      active: dataset.active
    })
  } catch (error) {
    console.error('Update status failed:', error)
    // 恢复原状态
    dataset.active = !dataset.active
  }
}

// 删除数据集
const deleteDataset = async (datasetId, index) => {
  try {
    await testStore.deleteDataset(datasetId)
    await testStore.fetchTestCase(testCase.value.id)
  } catch (error) {
    console.error('Delete dataset failed:', error)
  }
}

const formatDateTime = (dateTime) => {
  if (!dateTime) return '-'
  const date = new Date(dateTime)
  return date.toLocaleString('zh-CN')
}

// 生命周期
onMounted(async () => {
  const testId = route.params.id
  if (testId) {
    await testStore.fetchTestCase(testId)
  }
})
</script>

<style scoped>
.test-case-detail {
  padding: 10px;
}

.loading-container {
  padding: 20px;
}

.action-buttons {
  display: flex;
  gap: 10px;
}

.parameters {
  display: flex;
  flex-wrap: wrap;
  gap: 5px;
}

.param-item {
  display: flex;
  align-items: center;
  margin-bottom: 10px;
}

.value-text {
  color: #409eff;
  font-family: monospace;
}

.no-value {
  color: #c0c4cc;
}

.table-input {
  margin-bottom: 20px;
}

.parsed-preview {
  margin-top: 20px;
  padding: 20px;
  background-color: #f5f7fa;
  border-radius: 4px;
}
</style>