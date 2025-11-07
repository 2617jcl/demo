package com.example.uitest.controller;

import com.example.uitest.model.*;
import com.example.uitest.service.StepBatchExecuteService;
import com.example.uitest.service.ParameterizedTestService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.ArrayList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 步骤批量执行控制器
 */
@RestController
@RequestMapping("/api/test/steps")
@CrossOrigin(origins = {"http://localhost:8080", "http://localhost:3000", "http://127.0.0.1:8080", "http://localhost:5173", "http://127.0.0.1:5173"})
public class StepBatchController {

    private static final Logger logger = LoggerFactory.getLogger(StepBatchController.class);

    @Autowired
    private StepBatchExecuteService stepBatchExecuteService;

    @Autowired
    private ParameterizedTestService parameterizedTestService;

    /**
     * 批量执行选定的步骤（同步）
     */
    @PostMapping("/batch-execute")
    public ResponseEntity<StepBatchResult> executeStepsBatch(
            @RequestBody StepBatchExecuteRequest request) {

        try {
            StepBatchResult result = stepBatchExecuteService.executeStepsBatch(request);
            return ResponseEntity.ok(result);

        } catch (Exception e) {
            StepBatchResult errorResult = new StepBatchResult();
            errorResult.setBatchId(UUID.randomUUID().toString());
            errorResult.setStatus("FAILED");
            errorResult.setErrorMessage("执行失败: " + e.getMessage());
            errorResult.setStartTime(System.currentTimeMillis());
            errorResult.setEndTime(System.currentTimeMillis());
            errorResult.setDuration(0L);

            return ResponseEntity.status(500).body(errorResult);
        }
    }

    /**
     * 批量执行选定的步骤（异步）
     */
    @PostMapping("/batch-execute-async")
    public ResponseEntity<Map<String, Object>> executeStepsBatchAsync(
            @RequestBody StepBatchExecuteRequest request) {

        try {
            // 异步执行
            CompletableFuture<StepBatchResult> future =
                stepBatchExecuteService.executeStepsBatchAsync(request);

            // 立即返回批次ID
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "步骤批量执行已启动");
            response.put("batchId", "pending");

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "启动失败: " + e.getMessage());
            return ResponseEntity.status(500).body(errorResponse);
        }
    }

    /**
     * 从参数化测试执行选定的步骤
     */
    @PostMapping("/execute-from-parameterized")
    public ResponseEntity<StepBatchResult> executeStepsFromParameterized(
            @RequestBody Map<String, Object> request) {

        try {
            String testId = (String) request.get("testId");
            String datasetId = (String) request.get("datasetId");
            @SuppressWarnings("unchecked")
            List<Integer> stepIndexes = (List<Integer>) request.get("stepIndexes");
            Boolean continueOnFailure = (Boolean) request.getOrDefault("continueOnFailure", false);

            // 获取参数化测试
            ParameterizedTestCase paramTest = parameterizedTestService.getParameterizedTest(testId);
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
                TestDataset dataset = parameterizedTestService.getDatasetById(datasetId);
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
            StepBatchResult result = stepBatchExecuteService.executeStepsBatch(executeRequest);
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
     * 执行单个步骤（带参数）
     */
    @PostMapping("/execute-single")
    public ResponseEntity<Map<String, Object>> executeSingleStep(
            @RequestBody Map<String, Object> request) {

        try {
            // 解析请求
            TestInstruction step = new TestInstruction();
            step.setAction((String) request.get("action"));
            step.setTarget((String) request.get("target"));
            step.setValue((String) request.get("value"));
            step.setStepDescription((String) request.get("stepDescription"));

            String targetURL = (String) request.get("targetURL");
            @SuppressWarnings("unchecked")
            Map<String, Object> parameters = (Map<String, Object>) request.get("parameters");

            // 创建批量执行请求（单个步骤）
            StepBatchExecuteRequest executeRequest = new StepBatchExecuteRequest();
            executeRequest.setTargetURL(targetURL);
            executeRequest.setSteps(List.of(step));
            executeRequest.setParameters(parameters);
            executeRequest.setScreenshotAfterStep(true);

            // 执行步骤
            StepBatchResult batchResult = stepBatchExecuteService.executeStepsBatch(executeRequest);

            // 返回结果
            Map<String, Object> response = new HashMap<>();
            response.put("success", batchResult.isAllSuccess());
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
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("status", "FAILED");
            errorResponse.put("errorMessage", e.getMessage());
            return ResponseEntity.status(500).body(errorResponse);
        }
    }

    /**
     * 获取批次执行结果
     */
    @GetMapping("/batch/{batchId}")
    public ResponseEntity<StepBatchResult> getBatchResult(@PathVariable String batchId) {
        StepBatchResult result = stepBatchExecuteService.getBatchResult(batchId);

        if (result == null) {
            StepBatchResult notFound = new StepBatchResult();
            notFound.setBatchId(batchId);
            notFound.setStatus("NOT_FOUND");
            notFound.setErrorMessage("批次不存在或已过期");
            return ResponseEntity.status(404).body(notFound);
        }

        return ResponseEntity.ok(result);
    }

    /**
     * 获取所有正在执行的批次
     */
    @GetMapping("/batches/running")
    public ResponseEntity<List<StepBatchResult>> getRunningBatches() {
        List<StepBatchResult> batches = stepBatchExecuteService.getRunningBatches();
        return ResponseEntity.ok(batches);
    }

    /**
     * 清理已完成的批次
     */
    @DeleteMapping("/batches/cleanup")
    public ResponseEntity<Map<String, Object>> cleanupCompletedBatches() {
        try {
            stepBatchExecuteService.cleanupCompletedBatches();

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "已清理完成的批次");

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "清理失败: " + e.getMessage());

            return ResponseEntity.status(500).body(errorResponse);
        }
    }
}