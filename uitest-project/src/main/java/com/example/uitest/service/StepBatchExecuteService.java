package com.example.uitest.service;

import com.example.uitest.model.*;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 步骤批量执行服务
 */
@Service
public class StepBatchExecuteService {

    private static final Logger logger = LoggerFactory.getLogger(StepBatchExecuteService.class);

    private final NodeExecutorService nodeExecutorService;
    private final ParameterizedTestService parameterizedTestService;

    // 存储正在执行的批次
    private final Map<String, StepBatchResult> runningBatches = new ConcurrentHashMap<>();

    public StepBatchExecuteService(NodeExecutorService nodeExecutorService,
                                 ParameterizedTestService parameterizedTestService) {
        this.nodeExecutorService = nodeExecutorService;
        this.parameterizedTestService = parameterizedTestService;
    }

    /**
     * 批量执行选定的步骤
     */
    public StepBatchResult executeStepsBatch(StepBatchExecuteRequest request) {
        // 生成批次ID
        String batchId = UUID.randomUUID().toString();

        StepBatchResult batchResult = new StepBatchResult();
        batchResult.setBatchId(batchId);
        batchResult.setStatus("RUNNING");
        batchResult.setStartTime(System.currentTimeMillis());
        batchResult.setExecuteMode(request.getExecuteMode());
        batchResult.setStepResults(new ArrayList<>());
        batchResult.setLogs(new ArrayList<>());
        batchResult.setScreenshotPaths(new ArrayList<>());

        // 存储批次信息
        runningBatches.put(batchId, batchResult);

        try {
            // 如果是通过步骤索引执行，需要先获取测试用例信息
            String targetURL = request.getTargetURL();
            if (targetURL == null && request.getTestCaseId() != null) {
                ParameterizedTestCase paramTest = parameterizedTestService.getParameterizedTest(request.getTestCaseId());
                if (paramTest != null) {
                    targetURL = paramTest.getTargetURL();
                }
            }

            // 准备执行步骤
            List<TestInstruction> stepsToExecute = prepareSteps(request);
            batchResult.setTotalSteps(stepsToExecute.size());

            logger.info("开始批量执行步骤，批次ID: {}, 步骤数: {}, 执行模式: {}, URL: {}",
                       batchId, stepsToExecute.size(), request.getExecuteMode(), targetURL);
            logger.debug("请求参数 - testId: {}, datasetId: {}, stepIndexes: {}",
                        request.getTestCaseId(), request.getDatasetId(), request.getStepIndexes());
            for (int i = 0; i < stepsToExecute.size(); i++) {
                TestInstruction step = stepsToExecute.get(i);
                logger.debug("步骤 {}: action={}, target={}, value={}",
                            i, step.getAction(), step.getTarget(), step.getValue());
            }

            // 生成测试数据集参数
            Map<String, Object> parameters = prepareParameters(request);
            if (request.getDatasetId() != null) {
                batchResult.setDatasetName(getDatasetName(request.getDatasetId()));
            }

            // 执行所有步骤（在同一个浏览器会话中）
            executeAllStepsTogether(batchResult, stepsToExecute, parameters, request, targetURL);

            // 更新最终状态
            batchResult.setStatus("COMPLETED");
            batchResult.setEndTime(System.currentTimeMillis());
            if (batchResult.getEndTime() != null && batchResult.getStartTime() != null) {
                batchResult.setDuration(batchResult.getEndTime() - batchResult.getStartTime());
            } else {
                batchResult.setDuration(0L);
            }

            logger.info("步骤批量执行完成，批次ID: {}, 成功: {}, 失败: {}, 耗时: {}ms",
                       batchId, batchResult.getSuccessCount(), batchResult.getFailureCount(), batchResult.getDuration());

        } catch (Exception e) {
            logger.error("步骤批量执行失败，批次ID: " + batchId, e);
            batchResult.setStatus("FAILED");
            batchResult.setErrorMessage(e.getMessage());
            batchResult.setEndTime(System.currentTimeMillis());
            if (batchResult.getEndTime() != null && batchResult.getStartTime() != null) {
                batchResult.setDuration(batchResult.getEndTime() - batchResult.getStartTime());
            } else {
                batchResult.setDuration(0L);
            }
        }

        // 生成HTML报告
        generateHtmlReport(batchResult);

        return batchResult;
    }

    /**
     * 异步批量执行步骤
     */
    public CompletableFuture<StepBatchResult> executeStepsBatchAsync(StepBatchExecuteRequest request) {
        return CompletableFuture.supplyAsync(() -> executeStepsBatch(request));
    }

    /**
     * 准备要执行的步骤
     */
    private List<TestInstruction> prepareSteps(StepBatchExecuteRequest request) {
        List<TestInstruction> steps = new ArrayList<>();

        // 如果直接提供了步骤列表
        if (request.getSteps() != null && !request.getSteps().isEmpty()) {
            steps.addAll(request.getSteps());
        }
        // 如果提供了步骤索引，需要从测试用例中获取
        else if (request.getStepIndexes() != null && !request.getStepIndexes().isEmpty()
                && request.getTestCaseId() != null) {
            // 从参数化测试服务中获取测试用例
            try {
                ParameterizedTestCase paramTest = parameterizedTestService.getParameterizedTest(request.getTestCaseId());
                if (paramTest != null && paramTest.getTemplateSteps() != null) {
                    logger.info("从参数化测试 {} 获取步骤，索引: {}",
                               paramTest.getName(), request.getStepIndexes());

                    // 根据索引获取步骤
                    for (Integer index : request.getStepIndexes()) {
                        if (index >= 0 && index < paramTest.getTemplateSteps().size()) {
                            TestInstruction step = paramTest.getTemplateSteps().get(index);
                            steps.add(step);
                            logger.debug("添加步骤 {}: {}", index, step.getStepDescription());
                        } else {
                            logger.warn("步骤索引 {} 超出范围", index);
                        }
                    }
                } else {
                    logger.error("未找到参数化测试: {}", request.getTestCaseId());
                }
            } catch (Exception e) {
                logger.error("获取测试用例步骤失败", e);
            }
        }

        return steps;
    }

    /**
     * 准备执行参数
     */
    private Map<String, Object> prepareParameters(StepBatchExecuteRequest request) {
        Map<String, Object> parameters = new HashMap<>();

        // 如果有数据集，先加载数据集参数
        if (request.getDatasetId() != null) {
            try {
                // 从所有参数化测试中查找数据集
                List<ParameterizedTestCase> tests = parameterizedTestService.getAllParameterizedTests();
                for (ParameterizedTestCase test : tests) {
                    for (TestDataset dataset : test.getDatasets()) {
                        if (dataset.getId().equals(request.getDatasetId())) {
                            parameters.putAll(dataset.getParameters());
                            break;
                        }
                    }
                }
            } catch (Exception e) {
                logger.warn("无法加载数据集参数: " + request.getDatasetId(), e);
            }
        }

        // 然后覆盖请求中的参数
        if (request.getParameters() != null) {
            parameters.putAll(request.getParameters());
        }

        return parameters;
    }

    /**
     * 顺序执行步骤
     */
    private void executeStepsSequential(StepBatchResult batchResult,
                                       List<TestInstruction> steps,
                                       Map<String, Object> parameters,
                                       StepBatchExecuteRequest request,
                                       String targetURL) {
        for (int i = 0; i < steps.size(); i++) {
            TestInstruction step = steps.get(i);

            // 替换步骤中的占位符
            TestInstruction actualStep = replaceStepPlaceholders(step, parameters);
            actualStep.setStepIndex(i);

            // 执行前截图
            if (request.isScreenshotBeforeStep()) {
                takeScreenshot(batchResult, "before_step_" + i);
            }

            // 执行步骤
            StepExecutionResult stepResult = executeSingleStep(actualStep, targetURL);
            batchResult.addStepResult(stepResult);

            // 执行后截图
            if (request.isScreenshotAfterStep()) {
                takeScreenshot(batchResult, "after_step_" + i);
            }

            // 记录日志
            batchResult.getLogs().add(String.format("[步骤 %d] %s - %s",
                                                   i + 1, step.getStepDescription(), stepResult.getStatus()));

            // 如果步骤失败且设置了不继续执行
            if (stepResult.isFailed() && !request.isContinueOnFailure()) {
                logger.warn("步骤 {} 执行失败，停止后续执行", i + 1);
                // 标记剩余步骤为跳过
                for (int j = i + 1; j < steps.size(); j++) {
                    StepExecutionResult skippedResult = new StepExecutionResult();
                    skippedResult.setStepIndex(j);
                    skippedResult.setStepDescription(steps.get(j).getStepDescription());
                    skippedResult.setStatus("SKIPPED");
                    skippedResult.setStartTime(System.currentTimeMillis());
                    skippedResult.setEndTime(System.currentTimeMillis());
                    skippedResult.setDuration(0L);
                    batchResult.addStepResult(skippedResult);
                }
                break;
            }

            // 步骤间等待
            if (request.getStepInterval() > 0 && i < steps.size() - 1) {
                try {
                    Thread.sleep(request.getStepInterval());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
    }

    /**
     * 并行执行步骤（实验性功能）
     */
    private void executeStepsParallel(StepBatchResult batchResult,
                                      List<TestInstruction> steps,
                                      Map<String, Object> parameters,
                                      StepBatchExecuteRequest request,
                                      String targetURL) {
        // 并行执行所有步骤
        List<CompletableFuture<StepExecutionResult>> futures = steps.stream()
            .map(step -> {
                TestInstruction actualStep = replaceStepPlaceholders(step, parameters);
                return CompletableFuture.supplyAsync(() -> executeSingleStep(actualStep, targetURL));
            })
            .collect(Collectors.toList());

        // 等待所有步骤完成
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

        // 收集结果
        for (int i = 0; i < futures.size(); i++) {
            try {
                StepExecutionResult result = futures.get(i).get();
                result.setStepIndex(i);
                batchResult.addStepResult(result);
            } catch (Exception e) {
                logger.error("获取步骤 {} 执行结果失败", i, e);
                StepExecutionResult errorResult = new StepExecutionResult();
                errorResult.setStepIndex(i);
                errorResult.setStatus("FAILED");
                errorResult.setErrorMessage(e.getMessage());
                batchResult.addStepResult(errorResult);
            }
        }
    }

    /**
     * 执行单个步骤
     */
    private StepExecutionResult executeSingleStep(TestInstruction step, String targetURL) {
        StepExecutionResult result = new StepExecutionResult();
        result.setStepIndex(step.getStepIndex());
        result.setStepDescription(step.getStepDescription());
        result.setAction(step.getAction());
        result.setTarget(step.getTarget());
        result.setValue(step.getValue());
        result.setStartTime(System.currentTimeMillis());

        try {
            // 创建只包含单个步骤的测试用例
            TestCase singleStepTestCase = new TestCase();
            singleStepTestCase.setId("step_" + step.getStepIndex());
            singleStepTestCase.setTargetURL(targetURL);
            singleStepTestCase.getSteps().add(step);

            // 执行测试用例
            ExecutionResult executionResult = nodeExecutorService.executeTestCase(singleStepTestCase, null);

            // 解析结果
            if (executionResult.getStatus().equals("SUCCESS")) {
                result.setStatus("SUCCESS");
            } else {
                result.setStatus("FAILED");
                result.setErrorMessage(executionResult.getError());

                // 从失败步骤中获取详细信息
                if (!executionResult.getFailedSteps().isEmpty()) {
                    ExecutionResult.FailedStepDetail failedStep = executionResult.getFailedSteps().get(0);
                    result.setErrorDetails(failedStep.getErrorMessage());
                    result.setRepairSuggestion(failedStep.getSuggestedFix());
                    result.setScreenshotPath(failedStep.getScreenshotPath());
                }
            }

        } catch (Exception e) {
            logger.error("执行步骤失败", e);
            result.setStatus("FAILED");
            result.setErrorMessage(e.getMessage());
        }

        result.setEndTime(System.currentTimeMillis());
        if (result.getEndTime() != null && result.getStartTime() != null) {
            result.setDuration(result.getEndTime() - result.getStartTime());
        } else {
            result.setDuration(0L);
        }

        return result;
    }

    /**
     * 替换步骤中的占位符
     */
    private TestInstruction replaceStepPlaceholders(TestInstruction step, Map<String, Object> parameters) {
        TestInstruction newStep = new TestInstruction();
        newStep.setAction(step.getAction());
        newStep.setStepIndex(step.getStepIndex());

        // 替换目标中的占位符
        if (step.getTarget() != null) {
            String target = step.getTarget();
            for (Map.Entry<String, Object> entry : parameters.entrySet()) {
                String placeholder = "${" + entry.getKey() + "}";
                if (target.contains(placeholder)) {
                    target = target.replace(placeholder, String.valueOf(entry.getValue()));
                }
            }
            newStep.setTarget(target);
        }

        // 替换值中的占位符
        if (step.getValue() != null) {
            String value = step.getValue();
            for (Map.Entry<String, Object> entry : parameters.entrySet()) {
                String placeholder = "${" + entry.getKey() + "}";
                if (value.contains(placeholder)) {
                    value = value.replace(placeholder, String.valueOf(entry.getValue()));
                }
            }
            newStep.setValue(value);
        }

        newStep.setStepDescription(step.getStepDescription());

        return newStep;
    }

    /**
     * 获取数据集名称
     */
    private String getDatasetName(String datasetId) {
        try {
            // 从所有参数化测试中查找数据集
            List<ParameterizedTestCase> tests = parameterizedTestService.getAllParameterizedTests();
            for (ParameterizedTestCase test : tests) {
                for (TestDataset dataset : test.getDatasets()) {
                    if (dataset.getId().equals(datasetId)) {
                        return dataset.getName();
                    }
                }
            }
        } catch (Exception e) {
            logger.warn("无法获取数据集名称: " + datasetId, e);
        }
        return datasetId; // 如果找不到，返回ID
    }

    /**
     * 截图功能
     */
    private void takeScreenshot(StepBatchResult batchResult, String name) {
        // 这里需要实现截图功能
        // 暂时添加占位符路径
        String screenshotPath = "screenshots/" + batchResult.getBatchId() + "/" + name + ".png";
        batchResult.getScreenshotPaths().add(screenshotPath);
    }

    /**
     * 生成HTML报告
     */
    private void generateHtmlReport(StepBatchResult batchResult) {
        // 这里需要实现HTML报告生成
        // 暂时设置占位符路径
        String reportPath = "reports/step_batch_" + batchResult.getBatchId() + ".html";
        batchResult.setHtmlReportPath(reportPath);
    }

    /**
     * 获取批次执行结果
     */
    public StepBatchResult getBatchResult(String batchId) {
        return runningBatches.get(batchId);
    }

    /**
     * 获取所有正在执行的批次
     */
    public List<StepBatchResult> getRunningBatches() {
        return new ArrayList<>(runningBatches.values());
    }

    /**
     * 清理已完成的批次
     */
    public void cleanupCompletedBatches() {
        runningBatches.entrySet().removeIf(entry -> {
            StepBatchResult result = entry.getValue();
            return "COMPLETED".equals(result.getStatus()) ||
                   "FAILED".equals(result.getStatus()) ||
                   "CANCELLED".equals(result.getStatus());
        });
    }

    /**
     * 在同一个浏览器会话中执行所有步骤
     */
    private void executeAllStepsTogether(StepBatchResult batchResult,
                                         List<TestInstruction> steps,
                                         Map<String, Object> parameters,
                                         StepBatchExecuteRequest request,
                                         String targetURL) {
        // 创建包含所有步骤的测试用例
        TestCase testCase = new TestCase();
        testCase.setId("batch_" + batchResult.getBatchId());
        testCase.setTargetURL(targetURL);
        testCase.setStopOnFailure(!request.isContinueOnFailure());

        // 将所有步骤添加到测试用例中
        for (int i = 0; i < steps.size(); i++) {
            TestInstruction step = steps.get(i);
            // 替换步骤中的占位符
            TestInstruction actualStep = replaceStepPlaceholders(step, parameters);
            actualStep.setStepIndex(i + 1); // 设置步骤序号
            testCase.getSteps().add(actualStep);
        }

        try {
            logger.info("执行批量测试用例，包含 {} 个步骤", testCase.getSteps().size());

            // 执行测试用例（所有步骤在同一个浏览器会话中）
            ExecutionResult executionResult = nodeExecutorService.executeTestCase(testCase, null);

            // 解析结果 - 改进成功率统计逻辑
            // 即使整体状态不是SUCCESS，也要正确统计每个步骤的成功/失败状态
            if (executionResult.getStatus().equals("SUCCESS") ||
                executionResult.getStatus().equals("PARTIAL_SUCCESS")) {

                // 创建所有步骤的结果
                for (int i = 0; i < steps.size(); i++) {
                    StepExecutionResult stepResult = new StepExecutionResult();
                    stepResult.setStepIndex(i);
                    stepResult.setStepDescription(steps.get(i).getStepDescription());
                    stepResult.setAction(steps.get(i).getAction());
                    stepResult.setTarget(steps.get(i).getTarget());
                    stepResult.setValue(steps.get(i).getValue());

                    // 检查这个步骤是否在失败列表中
                    final int currentIndex = i;
                    boolean isFailedStep = executionResult.getFailedSteps().stream()
                        .anyMatch(failed -> failed.getExecutionIndex() - 1 == currentIndex);

                    if (isFailedStep) {
                        // 找到对应的失败信息
                        ExecutionResult.FailedStepDetail failedDetail = executionResult.getFailedSteps().stream()
                            .filter(failed -> failed.getExecutionIndex() - 1 == currentIndex)
                            .findFirst()
                            .orElse(null);

                        stepResult.setStatus("FAILED");
                        stepResult.setErrorMessage(failedDetail != null ? failedDetail.getErrorMessage() : "步骤执行失败");
                        stepResult.setErrorDetails(failedDetail != null ? failedDetail.getErrorMessage() : "步骤执行失败");
                        stepResult.setScreenshotPath(failedDetail != null ? failedDetail.getScreenshotPath() : null);
                    } else {
                        // 步骤成功
                        stepResult.setStatus("SUCCESS");
                    }

                    stepResult.setStartTime(batchResult.getStartTime());
                    stepResult.setEndTime(batchResult.getEndTime());
                    if (batchResult.getEndTime() != null && batchResult.getStartTime() != null) {
                        stepResult.setDuration(batchResult.getEndTime() - batchResult.getStartTime());
                    } else {
                        stepResult.setDuration(0L);
                    }

                    batchResult.addStepResult(stepResult);
                }

                if (executionResult.getStatus().equals("SUCCESS")) {
                    batchResult.addLog("所有步骤执行成功");
                } else {
                    batchResult.addLog("部分步骤执行成功，存在失败的步骤");
                }

                // 成功或部分成功的情况，步骤已经添加完毕，直接返回
                return;
            } else {
                // 处理失败情况
                batchResult.setErrorMessage(executionResult.getError());

                // 从失败步骤中获取详细信息
                if (!executionResult.getFailedSteps().isEmpty()) {
                    for (ExecutionResult.FailedStepDetail failedStep : executionResult.getFailedSteps()) {
                        StepExecutionResult stepResult = new StepExecutionResult();
                        stepResult.setStepIndex(failedStep.getExecutionIndex() - 1);
                        stepResult.setStepDescription(failedStep.getOriginalDescription());
                        stepResult.setStatus("FAILED");
                        stepResult.setErrorMessage(failedStep.getErrorMessage());
                        stepResult.setErrorDetails(failedStep.getErrorMessage());
                        stepResult.setRepairSuggestion(failedStep.getSuggestedFix());
                        stepResult.setScreenshotPath(failedStep.getScreenshotPath());

                        batchResult.addStepResult(stepResult);
                    }
                }

                // 为成功执行的步骤创建结果
                int failedIndex = executionResult.getFailedSteps().isEmpty() ?
                    steps.size() :
                    executionResult.getFailedSteps().get(0).getExecutionIndex() - 1;

                for (int i = 0; i < Math.min(failedIndex, steps.size()); i++) {
                    final int currentIndex = i;
                    if (!batchResult.getStepResults().stream()
                            .anyMatch(r -> r.getStepIndex() == currentIndex)) {
                        StepExecutionResult stepResult = new StepExecutionResult();
                        stepResult.setStepIndex(i);
                        stepResult.setStepDescription(steps.get(currentIndex).getStepDescription());
                        stepResult.setAction(steps.get(currentIndex).getAction());
                        stepResult.setTarget(steps.get(currentIndex).getTarget());
                        stepResult.setValue(steps.get(currentIndex).getValue());
                        stepResult.setStatus("SUCCESS");
                        stepResult.setStartTime(batchResult.getStartTime());
                        stepResult.setEndTime(batchResult.getEndTime());
                        if (batchResult.getEndTime() != null && batchResult.getStartTime() != null) {
                            stepResult.setDuration(batchResult.getEndTime() - batchResult.getStartTime());
                        } else {
                            stepResult.setDuration(0L);
                        }

                        batchResult.addStepResult(stepResult);
                    }
                }

                // 为后续步骤创建跳过结果
                for (int i = failedIndex + 1; i < steps.size(); i++) {
                    StepExecutionResult stepResult = new StepExecutionResult();
                    stepResult.setStepIndex(i);
                    stepResult.setStepDescription(steps.get(i).getStepDescription());
                    stepResult.setStatus("SKIPPED");
                    stepResult.setStartTime(batchResult.getStartTime());
                    stepResult.setEndTime(batchResult.getEndTime());
                    stepResult.setDuration(0L);

                    batchResult.addStepResult(stepResult);
                }
            }

            // 设置截图和报告路径
            if (executionResult.getScreenshotPath() != null) {
                batchResult.getScreenshotPaths().add(executionResult.getScreenshotPath());
            }
            if (executionResult.getHtmlReportPath() != null) {
                batchResult.setHtmlReportPath(executionResult.getHtmlReportPath());
            }

        } catch (Exception e) {
            logger.error("批量执行步骤失败", e);
            batchResult.setErrorMessage(e.getMessage());

            // 为所有步骤创建失败结果
            for (int i = 0; i < steps.size(); i++) {
                StepExecutionResult stepResult = new StepExecutionResult();
                stepResult.setStepIndex(i);
                stepResult.setStepDescription(steps.get(i).getStepDescription());
                stepResult.setStatus("FAILED");
                stepResult.setErrorMessage(e.getMessage());
                stepResult.setStartTime(System.currentTimeMillis());
                stepResult.setEndTime(System.currentTimeMillis());
                stepResult.setDuration(0L);

                batchResult.addStepResult(stepResult);
            }
        }
    }
}