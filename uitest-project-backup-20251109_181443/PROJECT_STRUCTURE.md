# UI自动化测试项目结构说明

## 项目概述
这是一个基于AI的UI自动化测试平台，采用Spring Boot + Vue.js + Node.js的混合架构，使用Midscene AI技术实现智能化的Web自动化测试。

## 步骤批量执行功能的核心文件

### 后端核心文件
```
src/main/java/com/example/uitest/
├── controller/
│   ├── TestController.java              # 原始测试API控制器
│   └── StepBatchController.java           # 步骤批量执行控制器（新增）
├── service/
│   ├── DocxParserService.java           # Word文档解析服务
│   ├── NodeExecutorService.java         # Node.js执行器服务
│   ├── ParameterizedTestService.java    # 参数化测试服务
│   └── StepBatchExecuteService.java     # 步骤批量执行服务（新增）
├── model/
│   ├── TestCase.java                    # 测试用例模型
│   ├── TestInstruction.java             # 测试指令模型
│   ├── ExecutionResult.java             # 执行结果模型（已扩展）
│   ├── ParameterizedTestCase.java       # 参数化测试用例模型
│   ├── TestDataset.java                 # 测试数据集模型
│   ├── StepBatchExecuteRequest.java     # 批量执行请求模型（新增）
│   ├── StepBatchResult.java             # 批量执行结果模型（新增）
│   └── StepExecutionResult.java         # 单步执行结果模型（新增）
└── config/
    └── CorsConfig.java                   # CORS配置（已更新）
```

### 前端核心文件
```
uitest-frontend/
├── src/
│   ├── views/
│   │   ├── TestManagement.vue           # 测试管理页面
│   │   ├── TestCaseDetail.vue           # 测试详情页面（已更新）
│   │   ├── TestHistory.vue              # 执行历史页面
│   │   └── Settings.vue                 # 设置页面
│   ├── store/
│   │   └── test.js                      # 状态管理（已更新）
│   └── api/
│       └── test.js                      # API封装（已更新）
├── package.json                         # 依赖配置
├── vite.config.js                       # Vite配置
└── index.html                          # 入口HTML
```

### Node.js执行引擎
```
scripts/
├── package.json                         # Node.js依赖配置
├── run_executor_enhanced.js           # 主执行脚本
└── node_modules/                       # 依赖包
```

## 必需的依赖

### Maven依赖（pom.xml）
- Spring Boot 3.x
- Spring Web
- Lombok
- Jackson
- Playwright（通过Node.js）

### Node.js依赖（scripts/package.json）
- @midscene/web
- playwright
- jszip
- xml2js
- axios

### Vue.js依赖（uitest-frontend/package.json）
- Vue 3
- Element Plus
- Pinia
- Vite
- Axios

## 配置文件

### 应用配置
- `src/main/resources/application.properties` - Spring Boot配置
- `application.yml` - YAML格式配置

### 构建配置
- `pom.xml` - Maven构建配置
- `vite.config.js` - Vite构建配置

## 执行流程

1. **文档上传** → 解析Word文档中的测试步骤
2. **参数化设置** → 创建测试数据集
3. **步骤选择** → 在前端选择要执行的步骤
4. **批量执行** → 通过API执行选定的步骤
5. **结果展示** → 在同一浏览器会话中执行所有步骤

## 端口配置
- 后端：8081端口
- 前端：5173端口（Vite默认）
- Node.js：通过Java进程调用

## 数据流程

1. 前端发送步骤批量执行请求
2. Spring Boot接收请求，准备测试数据
3. 创建包含所有步骤的TestCase
4. 调用Node.js执行器
5. 在单个浏览器会话中执行所有步骤
6. 返回详细的执行结果
7. 前端展示批量执行报告