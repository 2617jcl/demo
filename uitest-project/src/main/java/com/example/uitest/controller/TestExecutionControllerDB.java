package com.example.uitest.controller;

import com.example.uitest.model.*;
import com.example.uitest.service.ParameterizedTestCaseService;
import com.example.uitest.service.StepBatchExecuteServiceDB;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.HashMap;
import java.util.ArrayList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 测试执行统一入口控制器 - 数据库版本
 * 负责所有测试执行相关操作
 */
@RestController
@RequestMapping("/api/v1/executions")
@CrossOrigin(origins = {"http://localhost:8080", "http://localhost:3000", "http://127.0.0.1:8080", "http://localhost:5173", "http://127.0.0.1:5173"})
public class TestExecutionControllerDB {

    private static final Logger logger = LoggerFactory.getLogger(TestExecutionControllerDB.class);

    @Autowired
    private ParameterizedTestCaseService parameterizedTestCaseService;

    @Autowired
    private StepBatchExecuteServiceDB stepBatchExecuteServiceDB;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * 执行完整测试用例
     */
    @PostMapping("/testcases/{testId}")
    public ResponseEntity<Map<String, Object>> executeTestCase(
            @PathVariable String testId,
            @RequestParam(value = "stopOnFailure", defaultValue = "true") boolean stopOnFailure) {

        try {
            Map<String, Object> result = parameterizedTestCaseService.executeParameterizedTest(testId, stopOnFailure);

            return ResponseEntity.ok(Map.of(
                "success", true,
                "executionId", UUID.randomUUID().toString(),
                "result", result
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "error", "执行失败: " + e.getMessage()
            ));
        }
    }

    /**
     * 异步执行完整测试用例
     */
    @PostMapping("/testcases/{testId}/async")
    public CompletableFuture<ResponseEntity<Map<String, Object>>> executeTestCaseAsync(
            @PathVariable String testId,
            @RequestParam(value = "stopOnFailure", defaultValue = "true") boolean stopOnFailure) {

        String executionId = UUID.randomUUID().toString();

        return parameterizedTestCaseService.executeParameterizedTestAsync(testId, stopOnFailure)
            .thenApply(result -> ResponseEntity.ok(Map.of(
                "success", true,
                "executionId", executionId,
                "result", result
            )))
            .exceptionally(e -> ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "executionId", executionId,
                "error", "执行失败: " + e.getMessage()
            )));
    }

    /**
     * 批量执行多个测试用例
     */
    @PostMapping("/testcases/batch")
    public ResponseEntity<Map<String, Object>> batchExecute(
            @RequestBody List<String> testIds,
            @RequestParam(value = "stopOnFailure", defaultValue = "false") boolean stopOnFailure) {

        List<Map<String, Object>> results = new ArrayList<>();
        String batchExecutionId = UUID.randomUUID().toString();

        for (String testId : testIds) {
            try {
                Map<String, Object> result = parameterizedTestCaseService.executeParameterizedTest(testId, stopOnFailure);
                results.add(Map.of(
                    "testId", testId,
                    "success", true,
                    "result", result
                ));
            } catch (Exception e) {
                results.add(Map.of(
                    "testId", testId,
                    "success", false,
                    "error", e.getMessage()
                ));

                if (stopOnFailure) {
                    break;
                }
            }
        }

        return ResponseEntity.ok(Map.of(
            "success", true,
            "batchExecutionId", batchExecutionId,
            "results", results,
            "total", testIds.size(),
            "executed", results.size()
        ));
    }

    /**
     * 从参数化测试执行选定步骤
     */
    @PostMapping("/testcases/{testId}/steps")
    public ResponseEntity<StepBatchResult> executeStepsFromParameterized(
            @PathVariable String testId,
            @RequestBody Map<String, Object> request) {

        try {
            String datasetId = (String) request.get("datasetId");
            @SuppressWarnings("unchecked")
            List<Integer> stepIndexes = (List<Integer>) request.get("stepIndexes");
            Boolean continueOnFailure = (Boolean) request.getOrDefault("continueOnFailure", false);

            // 获取参数化测试
            ParameterizedTestCase paramTest = parameterizedTestCaseService.getParameterizedTest(testId);
            if (paramTest == null) {
                StepBatchResult errorResult = new StepBatchResult();
                errorResult.setBatchId(UUID.randomUUID().toString());
                errorResult.setStatus("FAILED");
                errorResult.setErrorMessage("参数化测试不存在: " + testId);
                return ResponseEntity.status(404).body(errorResult);
            }

            // 准备执行请求
            StepBatchExecuteRequest executeRequest = new StepBatchExecuteRequest();
            executeRequest.setTestCaseId(testId);
            executeRequest.setStepIndexes(stepIndexes);
            executeRequest.setTargetURL(paramTest.getTargetURL());
            executeRequest.setDatasetId(datasetId);
            executeRequest.setContinueOnFailure(continueOnFailure);
            executeRequest.setScreenshotAfterStep(true);

            // 获取数据集并生成带参数的步骤
            List<TestInstruction> actualSteps = new ArrayList<>();
            if (datasetId != null && !datasetId.trim().isEmpty()) {
                TestDataset dataset = parameterizedTestCaseService.getDatasetById(datasetId);
                if (dataset != null) {
                    TestCase testCaseWithParams = paramTest.generateTestCase(dataset);
                    List<TestInstruction> allTemplateSteps = testCaseWithParams.getSteps();

                    for (Integer index : stepIndexes) {
                        if (index >= 0 && index < allTemplateSteps.size()) {
                            actualSteps.add(allTemplateSteps.get(index));
                        }
                    }
                    executeRequest.setSteps(actualSteps);
                    executeRequest.setParameters(dataset.getParameters());
                }
            }

            // 执行步骤
            StepBatchResult result = stepBatchExecuteServiceDB.executeStepsBatch(executeRequest);
            return ResponseEntity.ok(result);

        } catch (Exception e) {
            StepBatchResult errorResult = new StepBatchResult();
            errorResult.setBatchId(UUID.randomUUID().toString());
            errorResult.setStatus("FAILED");
            errorResult.setErrorMessage("执行失败: " + e.getMessage());
            return ResponseEntity.status(500).body(errorResult);
        }
    }

    /**
     * 执行单个步骤（从测试用例上下文）
     */
    @PostMapping("/testcases/{testId}/steps/{stepIndex}")
    public ResponseEntity<Map<String, Object>> executeStep(
            @PathVariable String testId,
            @PathVariable int stepIndex,
            @RequestBody Map<String, Object> request) {
        try {
            // 获取参数化测试
            ParameterizedTestCase paramTest = parameterizedTestCaseService.getParameterizedTest(testId);
            if (paramTest == null) {
                return ResponseEntity.notFound().build();
            }

            String datasetId = (String) request.get("datasetId");

            // 获取实际步骤
            TestInstruction step = null;
            if (datasetId != null && !datasetId.trim().isEmpty()) {
                TestDataset dataset = parameterizedTestCaseService.getDatasetById(datasetId);
                if (dataset != null) {
                    TestCase testCaseWithParams = paramTest.generateTestCase(dataset);
                    if (stepIndex >= 0 && stepIndex < testCaseWithParams.getSteps().size()) {
                        step = testCaseWithParams.getSteps().get(stepIndex);
                    }
                }
            } else {
                // 使用模板步骤
                List<TestInstruction> templateSteps = paramTest.getTemplateSteps();
                if (stepIndex >= 0 && stepIndex < templateSteps.size()) {
                    step = templateSteps.get(stepIndex);
                }
            }

            if (step == null) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "步骤索引无效: " + stepIndex
                ));
            }

            // 创建批量执行请求（单个步骤）
            StepBatchExecuteRequest executeRequest = new StepBatchExecuteRequest();
            executeRequest.setTestCaseId(testId);
            executeRequest.setTargetURL(paramTest.getTargetURL());
            executeRequest.setSteps(List.of(step));
            executeRequest.setDatasetId(datasetId);
            executeRequest.setScreenshotAfterStep(true);

            // 执行步骤
            StepBatchResult batchResult = stepBatchExecuteServiceDB.executeStepsBatch(executeRequest);

            // 返回结果
            Map<String, Object> response = new HashMap<>();
            response.put("success", batchResult.isAllSuccess());
            response.put("executionId", batchResult.getBatchId());
            response.put("status", batchResult.getStatus());
            response.put("duration", batchResult.getDuration());

            if (!batchResult.getStepResults().isEmpty()) {
                StepExecutionResult stepResult = batchResult.getStepResults().get(0);
                response.put("stepStatus", stepResult.getStatus());
                response.put("errorMessage", stepResult.getErrorMessage());
                response.put("screenshotPath", stepResult.getScreenshotPath());
            }

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "error", "步骤执行失败: " + e.getMessage()
            ));
        }
    }

    /**
     * 获取执行结果
     */
    @GetMapping("/{executionId}")
    public ResponseEntity<Map<String, Object>> getExecutionResult(@PathVariable String executionId) {
        // 首先尝试从步骤批量执行中查找
        StepBatchResult batchResult = stepBatchExecuteServiceDB.getBatchResult(executionId);
        if (batchResult != null) {
            return ResponseEntity.ok(Map.of(
                "success", true,
                "executionType", "batch",
                "result", batchResult
            ));
        }

        // 如果找不到，返回未找到
        return ResponseEntity.notFound().build();
    }

    /**
     * 获取所有批次执行结果
     */
    @GetMapping("/batch-results")
    public ResponseEntity<Map<String, Object>> getAllBatchResults() {
        try {
            List<StepBatchResult> results = stepBatchExecuteServiceDB.getAllBatchResults();
            return ResponseEntity.ok(Map.of(
                "success", true,
                "results", results,
                "count", results.size()
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "error", "获取批次结果失败: " + e.getMessage()
            ));
        }
    }

    /**
     * 获取正在运行的执行
     */
    @GetMapping("/running")
    public ResponseEntity<List<StepBatchResult>> getRunningExecutions() {
        List<StepBatchResult> runningBatches = stepBatchExecuteServiceDB.getAllBatchResults();
        // 过滤出正在运行的批次
        List<StepBatchResult> running = runningBatches.stream()
            .filter(batch -> "RUNNING".equals(batch.getStatus()))
            .collect(java.util.stream.Collectors.toList());
        return ResponseEntity.ok(running);
    }

    /**
     * 清理已完成的执行
     */
    @DeleteMapping("/cleanup")
    public ResponseEntity<Map<String, Object>> cleanupCompletedExecutions() {
        try {
            stepBatchExecuteServiceDB.cleanupOldBatches();

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "已清理完成的执行");

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "清理失败: " + e.getMessage());

            return ResponseEntity.status(500).body(errorResponse);
        }
    }

    /**
     * 删除批次执行结果
     */
    @DeleteMapping("/batch/{batchId}")
    public ResponseEntity<Map<String, Object>> deleteBatchResult(@PathVariable String batchId) {
        try {
            boolean deleted = stepBatchExecuteServiceDB.deleteBatchResult(batchId);
            if (deleted) {
                return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "批次结果已删除"
                ));
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "error", "删除失败: " + e.getMessage()
            ));
        }
    }
}