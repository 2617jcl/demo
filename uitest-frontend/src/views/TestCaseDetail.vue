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
        <!-- 步骤操作工具栏 -->
        <div class="step-toolbar" style="margin-bottom: 10px">
          <el-button-group>
            <el-button
              size="small"
              type="primary"
              :disabled="selectedSteps.length === 0"
              :loading="batchExecuting"
              @click="executeSelectedSteps"
            >
              执行选定步骤 ({{ selectedSteps.length }})
            </el-button>
            <el-button
              size="small"
              type="info"
              @click="selectAllSteps"
            >
              全选
            </el-button>
            <el-button
              size="small"
              type="info"
              @click="clearSelection"
            >
              清空选择
            </el-button>
          </el-button-group>

          <el-select
            v-model="selectedDatasetId"
            placeholder="选择数据集（可选）"
            clearable
            size="small"
            style="width: 200px; margin-left: 10px"
          >
            <el-option
              v-for="dataset in testCase.datasets"
              :key="dataset.id"
              :label="dataset.name"
              :value="dataset.id"
            />
          </el-select>
        </div>

        <el-table
          :data="testCase.templateSteps"
          stripe
          @selection-change="handleSelectionChange"
        >
          <el-table-column type="selection" width="55" />
          <el-table-column type="index" label="序号" width="60" />
          <el-table-column prop="action" label="操作类型" width="120">
            <template #default="{ row }">
              <el-tag :type="getActionTypeColor(row.action)">
                {{ row.action }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="target" label="目标元素" min-width="200" />
          <el-table-column prop="value" label="输入值" width="200">
            <template #default="{ row }">
              <span v-if="row.value" class="value-text">
                {{ row.value }}
              </span>
              <span v-else class="no-value">-</span>
            </template>
          </el-table-column>
          <el-table-column prop="stepDescription" label="步骤描述" min-width="250" />
          <el-table-column label="操作" width="200" fixed="right">
            <template #default="{ row, $index }">
              <el-button
                size="small"
                type="primary"
                link
                :loading="singleStepExecuting[$index]"
                @click="executeSingleStep(row, $index)"
              >
                执行
              </el-button>
              <el-button
                size="small"
                type="warning"
                link
                @click="editStep(row, $index)"
              >
                编辑
              </el-button>
              <el-dropdown trigger="click" @command="handleInsertPlaceholder">
                <el-button size="small" type="success" link>
                  插入占位符<el-icon><arrow-down /></el-icon>
                </el-button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item :command="{index: $index, field: 'target', placeholder: '${username}'}">${username}</el-dropdown-item>
                    <el-dropdown-item :command="{index: $index, field: 'target', placeholder: '${password}'}">${password}</el-dropdown-item>
                    <el-dropdown-item :command="{index: $index, field: 'value', placeholder: '${username}'}">${username}</el-dropdown-item>
                    <el-dropdown-item :command="{index: $index, field: 'value', placeholder: '${password}'}">${password}</el-dropdown-item>
                    <el-dropdown-item divided :command="{index: $index, field: 'custom'}">自定义占位符...</el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </template>
          </el-table-column>
        </el-table>
      </el-card>

      <!-- 数据集管理 -->
      <el-card header="测试数据集">
        <el-table :data="testCase.datasets" stripe>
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

    <!-- 编辑步骤对话框 -->
    <el-dialog
      v-model="showEditStepDialog"
      title="编辑测试步骤"
      width="60%"
    >
      <el-form :model="editingStep" label-width="100px">
        <el-form-item label="操作类型">
          <el-select v-model="editingStep.action" style="width: 100%">
            <el-option label="AI操作" value="aiAction" />
            <el-option label="AI点击" value="aiTap" />
            <el-option label="AI输入" value="aiInput" />
            <el-option label="点击" value="click" />
            <el-option label="输入" value="input" />
          </el-select>
        </el-form-item>
        <el-form-item label="目标元素">
          <el-input
            v-model="editingStep.target"
            type="textarea"
            :rows="3"
            placeholder="例如：输入用户名为${username}，密码为${password}"
          />
          <div style="margin-top: 5px; color: #909399; font-size: 12px">
            提示：使用 ${参数名} 格式插入占位符，执行时将用数据集中的参数替换
          </div>
        </el-form-item>
        <el-form-item label="输入值">
          <el-input
            v-model="editingStep.value"
            placeholder="例如：${password}"
          />
        </el-form-item>
        <el-form-item label="步骤描述">
          <el-input
            v-model="editingStep.stepDescription"
            type="textarea"
            :rows="2"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showEditStepDialog = false">取消</el-button>
        <el-button type="primary" @click="saveStepEdit">保存</el-button>
      </template>
    </el-dialog>

    <!-- 批量执行结果对话框 -->
    <el-dialog
      v-model="showBatchResultDialog"
      title="批量执行结果"
      width="80%"
      :close-on-click-modal="false"
    >
      <div v-if="batchResult">
        <!-- 执行摘要 -->
        <el-descriptions :column="4" border style="margin-bottom: 20px">
          <el-descriptions-item label="执行状态">
            <el-tag :type="batchResult.status === 'COMPLETED' ? 'success' : 'danger'">
              {{ batchResult.status }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="总步骤数">
            {{ batchResult.totalSteps }}
          </el-descriptions-item>
          <el-descriptions-item label="成功数">
            <el-tag type="success">{{ batchResult.successCount }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="失败数">
            <el-tag type="danger">{{ batchResult.failureCount }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="成功率">
            {{ batchResult.successRate?.toFixed(2) || 0 }}%
          </el-descriptions-item>
          <el-descriptions-item label="执行时长">
            {{ (batchResult.duration / 1000).toFixed(2) }}秒
          </el-descriptions-item>
          <el-descriptions-item label="数据集" :span="2">
            {{ batchResult.datasetName || '无' }}
          </el-descriptions-item>
        </el-descriptions>

        <!-- 步骤执行详情 -->
        <el-card header="步骤执行详情" style="margin-bottom: 20px">
          <el-table :data="batchResult.stepResults" stripe>
            <el-table-column type="index" label="序号" width="60" />
            <el-table-column prop="stepDescription" label="步骤描述" min-width="200" />
            <el-table-column prop="action" label="操作类型" width="100" />
            <el-table-column prop="target" label="目标" min-width="150" />
            <el-table-column prop="value" label="输入值" width="150" />
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="row.status === 'SUCCESS' ? 'success' : 'danger'">
                  {{ row.status }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="耗时" width="100">
              <template #default="{ row }">
                {{ (row.duration / 1000).toFixed(2) }}s
              </template>
            </el-table-column>
            <el-table-column label="错误信息" min-width="200">
              <template #default="{ row }">
                <span v-if="row.errorMessage" class="error-message">
                  {{ row.errorMessage }}
                </span>
              </template>
            </el-table-column>
            <el-table-column label="截图" width="100">
              <template #default="{ row }">
                <el-button
                  v-if="row.screenshotPath"
                  size="small"
                  type="primary"
                  link
                  @click="viewScreenshot(row.screenshotPath)"
                >
                  查看
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>

        <!-- HTML报告 -->
        <div v-if="batchResult.htmlReportPath" style="text-align: center">
          <el-button type="primary" @click="openReport(batchResult.htmlReportPath)">
            查看详细报告
          </el-button>
        </div>
      </div>

      <template #footer>
        <el-button @click="showBatchResultDialog = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { useTestStore } from '@/store/test'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowDown } from '@element-plus/icons-vue'
import { testApi } from '@/api/test'

const route = useRoute()
const testStore = useTestStore()

// 响应式数据
const executing = ref(false)
const showAddDatasetDialog = ref(false)
const showEditDatasetDialog = ref(false)
const activeTab = ref('table')
const tableDataInput = ref('')
const parsedData = ref([])
const parsedColumns = ref([])
const currentEditIndex = ref(-1)

// 步骤批量执行相关
const selectedSteps = ref([])
const selectedDatasetId = ref('')
const batchExecuting = ref(false)
const singleStepExecuting = ref({})
const showBatchResultDialog = ref(false)
const batchResult = ref(null)

// 编辑步骤相关
const showEditStepDialog = ref(false)
const editingStep = ref({
  action: '',
  target: '',
  value: '',
  stepDescription: '',
  stepIndex: -1
})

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
    console.log('原始输入:', tableDataInput.value)
    console.log('分割后的行:', lines)

    if (lines.length < 2) {
      ElMessage.warning('请至少包含表头和一行数据')
      return
    }

    // 解析表头 - 尝试多种分隔符
    let headers
    if (lines[0].includes('\t')) {
      headers = lines[0].split('\t').map(h => h.trim())
    } else if (lines[0].includes(',')) {
      headers = lines[0].split(',').map(h => h.trim())
    } else {
      // 默认使用空格分隔（至少2个空格）
      if (lines[0].match(/\s{2,}/)) {
        headers = lines[0].split(/\s{2,}/).map(h => h.trim())
      } else {
        // 使用单个空格
        headers = lines[0].split(/\s+/).map(h => h.trim())
      }
    }

    console.log('解析的表头:', headers)
    parsedColumns.value = headers

    // 解析数据行
    const data = []
    for (let i = 1; i < lines.length; i++) {
      let values
      if (lines[i].includes('\t')) {
        values = lines[i].split('\t').map(v => v.trim())
      } else if (lines[i].includes(',')) {
        values = lines[i].split(',').map(v => v.trim())
      } else {
        // 默认使用空格分隔（至少2个空格）
        if (lines[i].match(/\s{2,}/)) {
          values = lines[i].split(/\s{2,}/).map(v => v.trim())
        } else {
          // 使用单个空格
          values = lines[i].split(/\s+/).map(v => v.trim())
        }
      }

      console.log(`第${i}行值:`, values)

      if (values.length === headers.length) {
        const row = {}
        headers.forEach((header, index) => {
          row[header] = values[index]
        })
        data.push(row)
        console.log(`第${i}行解析结果:`, row)
      } else {
        console.warn(`第${i}行列数不匹配: 表头${headers.length}列，数据${values.length}列`)
      }
    }

    parsedData.value = data
    ElMessage.success(`成功解析 ${data.length} 条数据`)
  } catch (error) {
    console.error('解析错误:', error)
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

// 步骤选择相关方法
const handleSelectionChange = (selection) => {
  selectedSteps.value = selection
}

const selectAllSteps = () => {
  selectedSteps.value = [...testCase.value.templateSteps]
}

const clearSelection = () => {
  selectedSteps.value = []
}

// 执行选定的步骤
const executeSelectedSteps = async () => {
  if (selectedSteps.value.length === 0) {
    ElMessage.warning('请选择要执行的步骤')
    return
  }

  // 检查是否有占位符但未选择数据集
  const hasPlaceholders = selectedSteps.value.some(step =>
    (step.target && step.target.includes('${')) ||
    (step.value && step.value.includes('${'))
  )

  if (hasPlaceholders && !selectedDatasetId.value) {
    ElMessage.warning('检测到步骤中包含占位符，请选择数据集')
    return
  }

  batchExecuting.value = true
  try {
    const stepIndexes = selectedSteps.value.map(step => testCase.value.templateSteps.indexOf(step))

    console.log('执行步骤 - 选择的数据集ID:', selectedDatasetId.value)
    console.log('可用数据集:', testCase.value.datasets)

    const result = await testStore.executeStepsFromParameterized(
      testCase.value.id,
      selectedDatasetId.value || null,
      stepIndexes,
      false
    )

    batchResult.value = result
    showBatchResultDialog.value = true

    const successRate = result.successRate || 0
    if (successRate === 100) {
      ElMessage.success(`批量执行成功，共执行 ${result.totalSteps} 个步骤`)
    } else {
      ElMessage.warning(`批量执行完成，成功率 ${successRate.toFixed(2)}%`)
    }
  } catch (error) {
    console.error('Batch execute failed:', error)
  } finally {
    batchExecuting.value = false
  }
}

// 执行单个步骤
const executeSingleStep = async (step, index) => {
  singleStepExecuting.value[index] = true
  try {
    const result = await testStore.executeStep({
      action: step.action,
      target: step.target,
      value: step.value,
      stepDescription: step.stepDescription,
      targetURL: testCase.value.targetURL,
      parameters: selectedDatasetId.value ? {} : undefined
    })

    if (result.success) {
      ElMessage.success(`步骤执行成功`)
    } else {
      ElMessage.error(`步骤执行失败: ${result.errorMessage}`)
    }
  } catch (error) {
    console.error('Execute step failed:', error)
  } finally {
    singleStepExecuting.value[index] = false
  }
}

// 查看截图
const viewScreenshot = (path) => {
  // 这里可以实现查看截图的功能
  ElMessage.info('截图功能待实现')
}

// 打开报告
const openReport = (path) => {
  window.open(path, '_blank')
}

const formatDateTime = (dateTime) => {
  if (!dateTime) return '-'
  const date = new Date(dateTime)
  return date.toLocaleString('zh-CN')
}

// 编辑步骤
const editStep = (step, index) => {
  editingStep.value = {
    action: step.action,
    target: step.target,
    value: step.value,
    stepDescription: step.stepDescription,
    stepIndex: index
  }
  showEditStepDialog.value = true
}

// 保存步骤编辑
const saveStepEdit = async () => {
  if (editingStep.value.stepIndex >= 0) {
    try {
      // 调用API更新步骤
      const response = await testApi.updateTestStep(
        testCase.value.id,
        editingStep.value.stepIndex,
        {
          action: editingStep.value.action,
          target: editingStep.value.target,
          value: editingStep.value.value,
          stepDescription: editingStep.value.stepDescription
        }
      )

      if (response.success) {
        // 更新本地数据
        const steps = testCase.value.templateSteps
        steps[editingStep.value.stepIndex] = {
          ...steps[editingStep.value.stepIndex],
          action: editingStep.value.action,
          target: editingStep.value.target,
          value: editingStep.value.value,
          stepDescription: editingStep.value.stepDescription
        }

        ElMessage.success('步骤已更新')
        showEditStepDialog.value = false
      }
    } catch (error) {
      ElMessage.error('更新失败: ' + error.message)
    }
  }
}

// 插入占位符
const handleInsertPlaceholder = async (command) => {
  const { index, field, placeholder } = command

  if (field === 'custom') {
    // 自定义占位符
    try {
      const { value } = await ElMessageBox.prompt('请输入占位符名称', '自定义占位符', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        inputPattern: /^\w+$/,
        inputErrorMessage: '占位符名称只能包含字母、数字和下划线'
      })
      const customPlaceholder = `${value}`
      insertPlaceholderAtCursor(index, field, customPlaceholder)
    } catch {
      // 用户取消
    }
  } else {
    insertPlaceholderAtCursor(index, field, placeholder)
  }
}

// 在光标位置插入占位符
const insertPlaceholderAtCursor = (stepIndex, field, placeholder) => {
  const step = testCase.value.templateSteps[stepIndex]
  const currentValue = step[field] || ''

  // 简单地追加占位符
  step[field] = currentValue + placeholder

  ElMessage.success(`已插入占位符: ${placeholder}`)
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