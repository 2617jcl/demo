# UI 自动化测试平台 - 开发文档

## 项目概述

这是一个基于 Spring Boot + Vue.js 的 Web UI 自动化测试平台，集成了 AI 智能元素识别技术。项目采用前后端分离架构，支持从 Word 文档导入测试用例，提供可视化的测试管理界面，并支持参数化测试和批量执行。

## 🏗️ 项目架构

### 技术栈

- **后端**: Spring Boot 3.5.7 + Java 17 + Maven
- **前端**: Vue.js 3.4 + Element Plus + Pinia + Vite
- **测试引擎**: Playwright + @midscene/web (AI 识别)
- **脚本执行**: Node.js 18+

## 📁 项目目录结构

```
demo/
├── README.md                    # 本文档
├── uitest-project/              # Spring Boot后端
│   ├── src/
│   │   └── main/
│   │       ├── java/com/example/uitest/
│   │       │   ├── UitestProjectApplication.java  # 主启动类
│   │       │   ├── config/
│   │       │   │   └── CorsConfig.java           # 跨域配置
│   │       │   ├── controller/                    # REST控制器层
│   │       │   │   ├── TestCaseController.java   # 测试用例管理API
│   │       │   │   └── StepBatchController.java  # 步骤批量执行API
│   │       │   ├── service/                       # 业务逻辑层
│   │       │   │   ├── DocxParserService.java    # Word文档解析服务
│   │       │   │   ├── NodeExecutorService.java  # Node.js测试执行服务
│   │       │   │   ├── ParameterizedTestService.java  # 参数化测试服务
│   │       │   │   └── StepBatchExecuteService.java   # 步骤批量执行服务
│   │       │   └── model/                         # 数据模型层
│   │       │       ├── TestCase.java              # 测试用例模型
│   │       │       ├── TestInstruction.java       # 测试指令模型
│   │       │       ├── TestDataset.java           # 测试数据集模型
│   │       │       ├── ParameterizedTestCase.java # 参数化测试用例模型
│   │       │       ├── ExecutionResult.java       # 执行结果模型
│   │       │       ├── StepBatchResult.java       # 步骤批量执行结果模型
│   │       │       ├── StepBatchExecuteRequest.java  # 批量执行请求模型
│   │       │       └── StepExecutionResult.java   # 步骤执行结果模型
│   │       └── resources/
│   │           └── application.yml                # 应用配置文件
│   ├── scripts/                                     # Node.js测试脚本
│   │   ├── run_executor_enhanced.js               # 增强版测试执行器
│   │   ├── run_executor.js                        # 基础测试执行器
│   │   ├── docx_parser.js                         # Word文档解析器
│   │   ├── html_report_generator.js               # HTML报告生成器
│   │   └── package.json                           # Node.js依赖配置
│   ├── pom.xml                                     # Maven配置文件
│   └── mvnw.cmd                                   # Maven包装器脚本
│
└── uitest-frontend/                                 # Vue.js前端
    ├── src/
    │   ├── main.js                                # 应用入口文件
    │   ├── App.vue                                # 根组件
    │   ├── api/                                   # API接口层
    │   │   └── test.js                            # 测试相关API封装
    │   ├── components/                            # 可复用组件
    │   │   ├── ExecutionResult.vue               # 执行结果展示组件
    │   │   └── TestCaseDetail.vue                # 测试用例详情组件
    │   ├── views/                                 # 页面视图
    │   │   ├── TestManagement.vue                # 测试管理页面
    │   │   ├── TestCaseDetail.vue                # 测试用例详情页面
    │   │   ├── TestHistory.vue                   # 测试历史页面
    │   │   └── Settings.vue                      # 设置页面
    │   ├── store/                                 # Pinia状态管理
    │   │   └── test.js                            # 测试状态管理
    │   ├── router/                                # Vue Router路由配置
    │   │   └── index.js                           # 路由定义
    │   └── assets/                                # 静态资源
    ├── public/                                    # 公共资源
    ├── index.html                                 # HTML模板
    ├── vite.config.js                             # Vite配置
    └── package.json                               # NPM依赖配置
```

## 🔧 核心类详细说明

### 后端核心类

#### 1. 控制器层 (Controller)

**TestCaseController.java** - 测试用例管理控制器

- **作用**: 处理测试用例的 CRUD 操作
- **主要 API**:
  - `POST /upload` - 上传 Word 文档创建测试用例
  - `GET /{testId}` - 获取测试用例详情
  - `POST /{testId}/execute` - 执行单个测试用例
  - `POST /batch-execute` - 批量执行测试用例
  - `POST /{testId}/datasets` - 添加测试数据集
  - `GET /health` - 健康检查

**StepBatchController.java** - 步骤批量执行控制器

- **作用**: 专门处理步骤级别的批量执行
- **主要 API**:
  - `POST /batch-execute` - 批量执行步骤
  - `POST /batch-execute-async` - 异步批量执行
  - `POST /execute-from-parameterized` - 从参数化测试执行选定步骤
  - `GET /batch/{batchId}` - 获取批次执行结果

#### 2. 服务层 (Service)

**DocxParserService.java** - Word 文档解析服务

- **作用**: 解析 Word 文档，提取测试用例信息
- **核心功能**:
  - 解析 Word 文档中的测试步骤
  - 识别操作类型（aiTap、aiInput、aiAction 等）
  - 提取目标 URL 和测试描述
  - 转换为 TestCase 对象

**NodeExecutorService.java** - Node.js 测试执行服务

- **作用**: 调用 Node.js 脚本执行浏览器自动化测试
- **核心功能**:
  - 启动 Node.js 进程执行测试脚本
  - 传递测试参数到 Node.js 环境
  - 捕获执行结果和日志
  - 管理浏览器实例生命周期

**ParameterizedTestService.java** - 参数化测试服务

- **作用**: 管理参数化测试用例和数据集
- **核心功能**:
  - 创建和管理参数化测试用例
  - 处理占位符替换（${parameter}）
  - 管理测试数据集
  - 执行参数化测试

**StepBatchExecuteService.java** - 步骤批量执行服务

- **作用**: 实现步骤级别的批量执行逻辑
- **核心功能**:
  - 管理批量执行的批次信息
  - 支持顺序执行和并行执行模式
  - 处理步骤间的依赖关系
  - 生成 HTML 报告
  - 管理执行会话和截图

#### 3. 模型层 (Model)

**TestCase.java** - 基础测试用例模型

```java
- id: 测试用例ID
- name: 测试名称
- targetURL: 目标URL
- steps: 测试步骤列表
- stopOnFailure: 失败时是否停止
```

**TestInstruction.java** - 测试指令模型

```java
- action: 操作类型（aiTap/aiInput/aiAction/wait）
- target: 目标元素描述
- value: 输入值（aiInput时使用）
- xpath: XPath定位器（可选）
- stepDescription: 步骤描述
```

**ParameterizedTestCase.java** - 参数化测试用例模型

```java
- 基于TestCase扩展
- templateSteps: 模板步骤（含占位符）
- datasets: 测试数据集列表
- 支持多数据集执行
```

**TestDataset.java** - 测试数据集模型

```java
- id: 数据集ID
- name: 数据集名称
- parameters: 参数键值对Map
- active: 是否启用
```

**ExecutionResult.java** - 执行结果模型

```java
- status: 执行状态（SUCCESS/PARTIAL_SUCCESS/ERROR/TIMEOUT）
- failedSteps: 失败步骤详情列表
- logs: 执行日志
- duration: 执行时长
- htmlReportPath: HTML报告路径
```

**StepBatchResult.java** - 步骤批量执行结果模型

```java
- batchId: 批次ID
- status: 批次状态（RUNNING/COMPLETED/FAILED/CANCELLED）
- totalSteps: 总步骤数
- successCount: 成功数
- failureCount: 失败数
- stepResults: 每个步骤的执行结果
- duration: 执行时长
```

### 前端核心组件

**TestManagement.vue** - 测试管理主页面

- **作用**: 展示所有测试用例列表
- **功能**:
  - 上传 Word 文档
  - 测试用例列表展示
  - 批量执行操作
  - 删除测试用例

**TestCaseDetail.vue** - 测试用例详情页面

- **作用**: 展示和编辑单个测试用例
- **功能**:
  - 查看测试步骤详情
  - 添加/编辑测试数据集
  - 执行选定步骤
  - 查看执行结果

**ExecutionResult.vue** - 执行结果展示组件

- **作用**: 展示测试执行结果
- **功能**:
  - 成功率统计
  - 失败步骤详情
  - 截图查看
  - HTML 报告链接

**store/test.js** - Pinia 状态管理

- **作用**: 管理测试相关的全局状态
- **状态**:
  - testCases: 测试用例列表
  - currentTestCase: 当前测试用例
  - executionResults: 执行结果列表
  - executingTests: 正在执行的测试

### Node.js 脚本

**run_executor_enhanced.js** - 增强版测试执行器

- **作用**: 核心测试执行引擎，集成 AI 识别
- **核心功能**:
  - AI 智能元素识别（使用@midscene/web）
  - 三层降级策略（AI → 选择器 → 键盘操作）
  - 页面跳转检测
  - 自动截图保存
  - 错误处理和重试机制

**docx_parser.js** - Word 文档解析器

- **作用**: 解析 Word 文档提取测试用例
- **依赖**: mammoth.js (Word 文档解析)

**html_report_generator.js** - HTML 报告生成器

- **作用**: 生成可视化的测试报告
- **功能**: 包含步骤详情、截图、成功率统计

## 🔄 核心业务流程

### 1. 测试用例创建流程

```
Word文档上传 → DocxParserService解析 → 创建ParameterizedTestCase → 保存到内存
```

### 2. 测试执行流程

```
前端发起执行 → ParameterizedTestService处理 → NodeExecutorService调用 →
Node.js脚本执行 → AI识别/操作 → 返回ExecutionResult → 前端展示结果
```

### 3. 步骤批量执行流程

```
选择步骤 → StepBatchExecuteService创建批次 → 在同一浏览器会话执行 →
生成StepBatchResult → 更新执行状态 → 生成HTML报告
```

## 🚀 快速启动指南

### 环境准备

```bash
# 检查Java版本
java -version  # 需要17+

# 检查Node.js版本
node -v  # 需要18+

# 检查Maven版本
mvn -v  # 需要3.8+
```

### 启动步骤

1. **启动后端**

```bash
cd uitest-project
./mvnw.cmd spring-boot:run
# 服务启动在 http://localhost:8081
```

2. **安装 Node.js 依赖**

```bash
cd scripts
npm install
```

3. **启动前端**

```bash
cd ../../uitest-frontend
npm install
npm run dev
# 前端启动在 http://localhost:5173
```
