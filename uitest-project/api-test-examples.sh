#!/bin/bash

# API 测试示例 - 测试步骤批量执行功能

BASE_URL="http://localhost:8081/api/test"

echo "=== 测试步骤批量执行 API 示例 ==="
echo ""

# 1. 批量执行步骤
echo "1. 批量执行登录步骤："
curl -X POST "${BASE_URL}/steps/batch-execute" \
  -H "Content-Type: application/json" \
  -d '{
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
        "stepDescription": "点击登录按钮"
      }
    ],
    "parameters": {
      "username": "admin",
      "password": "123456"
    },
    "continueOnFailure": false,
    "screenshotAfterStep": true
  }' | jq .

echo ""
echo "------------------------"
echo ""

# 2. 执行单个步骤
echo "2. 执行单个步骤（点击按钮）："
curl -X POST "${BASE_URL}/steps/execute-single" \
  -H "Content-Type: application/json" \
  -d '{
    "action": "aiTap",
    "target": "登录按钮",
    "stepDescription": "点击登录按钮",
    "targetURL": "https://example.com/login"
  }' | jq .

echo ""
echo "------------------------"
echo ""

# 3. 使用步骤索引执行（需要先创建参数化测试）
echo "3. 从参数化测试执行选定步骤："
curl -X POST "${BASE_URL}/steps/execute-from-parameterized" \
  -H "Content-Type: application/json" \
  -d '{
    "testId": "your-test-id",
    "datasetId": "your-dataset-id",
    "stepIndexes": [0, 1, 2],
    "continueOnFailure": true
  }' | jq .

echo ""
echo "------------------------"
echo ""

# 4. 获取批次执行结果
echo "4. 获取批次执行结果（使用上一步返回的batchId）："
BATCH_ID="replace-with-actual-batch-id"
curl -X GET "${BASE_URL}/steps/batch/${BATCH_ID}" | jq .

echo ""
echo "------------------------"
echo ""

# 5. 获取正在执行的批次列表
echo "5. 获取正在执行的批次列表："
curl -X GET "${BASE_URL}/steps/batches/running" | jq .

echo ""
echo "------------------------"
echo ""

# 6. 清理已完成的批次
echo "6. 清理已完成的批次："
curl -X DELETE "${BASE_URL}/steps/batches/cleanup" | jq .

echo ""
echo "=== 完成 ==="