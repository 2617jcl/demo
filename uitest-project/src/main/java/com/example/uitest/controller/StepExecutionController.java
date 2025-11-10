package com.example.uitest.controller;

import com.example.uitest.model.*;
import com.example.uitest.service.StepBatchExecuteServiceDB;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 独立步骤执行控制器
 * 处理不依赖测试用例的独立步骤执行（如调试、临时测试）
 */
@RestController
@RequestMapping("/api/v1/steps")
@CrossOrigin(origins = {"http://localhost:8080", "http://localhost:3000", "http://127.0.0.1:8080", "http://localhost:5173", "http://127.0.0.1:5173"})
public class StepExecutionController {

    private static final Logger logger = LoggerFactory.getLogger(StepExecutionController.class);

    @Autowired
    private StepBatchExecuteServiceDB stepBatchExecuteServiceDB;

    /**
     * 执行单个独立步骤
     */
    @PostMapping("/execute")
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
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("status", "FAILED");
            errorResponse.put("errorMessage", e.getMessage());
            return ResponseEntity.status(500).body(errorResponse);
        }
    }

    /**
     * 批量执行独立步骤
     */
    @PostMapping("/batch")
    public ResponseEntity<StepBatchResult> executeStepsBatch(
            @RequestBody StepBatchExecuteRequest request) {

        try {
            StepBatchResult result = stepBatchExecuteServiceDB.executeStepsBatch(request);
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
     * 获取批次执行结果
     */
    @GetMapping("/batch/{batchId}")
    public ResponseEntity<StepBatchResult> getBatchResult(@PathVariable String batchId) {
        StepBatchResult result = stepBatchExecuteServiceDB.getBatchResult(batchId);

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
     * 异步批量执行独立步骤
     */
    @PostMapping("/batch/async")
    public ResponseEntity<Map<String, Object>> executeStepsBatchAsync(
            @RequestBody StepBatchExecuteRequest request) {

        try {
            // 异步执行
            CompletableFuture<StepBatchResult> future =
                stepBatchExecuteServiceDB.executeStepsBatchAsync(request);

            // 立即返回批次ID
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "步骤批量执行已启动");
            response.put("executionId", "pending");

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "启动失败: " + e.getMessage());
            return ResponseEntity.status(500).body(errorResponse);
        }
    }
}