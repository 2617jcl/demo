# 测试步骤批量执行功能使用指南

## 功能概述

新增的步骤批量执行功能允许您：
1. **选择特定步骤执行** - 不必执行整个测试用例
2. **参数化步骤执行** - 使用不同参数执行相同步骤
3. **灵活的执行控制** - 控制失败时是否继续执行
4. **详细的执行报告** - 每个步骤独立的结果追踪

## API 接口

### 1. 批量执行步骤（同步）

```http
POST /api/test/steps/batch-execute
Content-Type: application/json

{
    "targetURL": "https://example.com/login",
    "steps": [
        {
            "action": "aiInput",
            "target": "用户名输入框",
            "value": "${username}",
            "stepDescription": "输入用户名"
        },
        {
            "action": "aiInput",
            "target": "密码输入框",
            "value": "${password}",
            "stepDescription": "输入密码"
        },
        {
            "action": "aiTap",
            "target": "登录按钮",
            "stepDescription": "点击登录"
        }
    ],
    "parameters": {
        "username": "admin",
        "password": "123456"
    },
    "continueOnFailure": false,
    "screenshotAfterStep": true,
    "executeMode": "SEQUENTIAL"
}
```

### 2. 从参数化测试执行选定步骤

```http
POST /api/test/steps/execute-from-parameterized
Content-Type: application/json

{
    "testId": "参数化测试ID",
    "datasetId": "数据集ID",
    "stepIndexes": [0, 1, 2],  // 要执行的步骤索引
    "continueOnFailure": true
}
```

### 3. 执行单个步骤

```http
POST /api/test/steps/execute-single
Content-Type: application/json

{
    "action": "aiTap",
    "target": "登录按钮",
    "stepDescription": "点击登录按钮",
    "targetURL": "https://example.com/login",
    "parameters": {
        "username": "testuser"
    }
}
```

### 4. 获取批次执行结果

```http
GET /api/test/steps/batch/{batchId}
```

### 5. 获取正在执行的批次列表

```http
GET /api/test/steps/batches/running
```

## 执行模式

### SEQUENTIAL（顺序执行）- 默认
- 按步骤顺序依次执行
- 支持步骤间等待时间设置
- 失败时可选择是否继续执行

### PARALLEL（并行执行）- 实验性
- 所有步骤同时执行
- 适用于相互独立的步骤
- 执行时间取决于最慢的步骤

## 参数化执行

使用占位符 `${参数名}` 在步骤中定义参数：

```json
{
    "steps": [
        {
            "action": "aiInput",
            "target": "${fieldType}输入框",
            "value": "${value}",
            "stepDescription": "输入${fieldType}"
        }
    ],
    "parameters": {
        "fieldType": "用户名",
        "value": "admin"
    }
}
```

## 响应示例

### 成功响应

```json
{
    "batchId": "uuid-1234",
    "status": "COMPLETED",
    "startTime": 1699123456789,
    "endTime": 1699123467890,
    "duration": 11101,
    "totalSteps": 3,
    "successCount": 3,
    "failureCount": 0,
    "skippedCount": 0,
    "successRate": 100.0,
    "executeMode": "SEQUENTIAL",
    "stepResults": [
        {
            "stepIndex": 0,
            "stepDescription": "输入用户名",
            "status": "SUCCESS",
            "duration": 1500,
            "action": "aiInput",
            "target": "用户名输入框",
            "value": "admin"
        },
        {
            "stepIndex": 1,
            "stepDescription": "输入密码",
            "status": "SUCCESS",
            "duration": 1200,
            "action": "aiInput",
            "target": "密码输入框",
            "value": "123456"
        },
        {
            "stepIndex": 2,
            "stepDescription": "点击登录",
            "status": "SUCCESS",
            "duration": 8401,
            "action": "aiTap",
            "target": "登录按钮"
        }
    ],
    "htmlReportPath": "reports/step_batch_uuid-1234.html",
    "screenshotPaths": [
        "screenshots/uuid-1234/after_step_0.png",
        "screenshots/uuid-1234/after_step_1.png",
        "screenshots/uuid-1234/after_step_2.png"
    ]
}
```

## 使用场景

### 1. 调试特定步骤
当测试用例很长时，可以选择性地执行部分步骤进行调试：

```json
{
    "stepIndexes": [5, 6, 7],  // 只执行第6-8步
    "continueOnFailure": true
}
```

### 2. 批量数据测试
使用不同参数执行相同的步骤组合：

```javascript
// 循环调用API，每次传入不同的参数
const testUsers = [
    { username: "admin", password: "123456" },
    { username: "user1", password: "pass1" },
    { username: "user2", password: "pass2" }
];

for (const user of testUsers) {
    await executeSteps({
        steps: loginSteps,
        parameters: user,
        continueOnFailure: true
    });
}
```

### 3. 冒烟测试
只执行核心功能步骤：

```json
{
    "steps": [
        { "action": "aiTap", "target": "首页" },
        { "action": "aiTap", "target": "搜索框" },
        { "action": "aiInput", "target": "搜索框", "value": "test" },
        { "action": "aiTap", "target": "搜索按钮" }
    ],
    "screenshotAfterStep": true
}
```

## 注意事项

1. **浏览器状态**：每个批次会使用新的浏览器实例
2. **步骤依赖**：并行执行模式下，步骤之间不应有依赖关系
3. **超时设置**：单个步骤默认超时时间为5分钟
4. **资源清理**：定期调用清理接口删除已完成的批次记录

## 与现有功能的关系

- **参数化测试**：步骤批量执行是参数化测试的补充，提供更细粒度的控制
- **完整测试用例执行**：原有的执行方式保持不变，适用于完整流程测试
- **数据集支持**：步骤批量执行可以使用参数化测试的数据集