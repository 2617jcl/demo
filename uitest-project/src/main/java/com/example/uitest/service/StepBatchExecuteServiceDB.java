package com.example.uitest.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.uitest.converter.StepBatchResultConverter;
import com.example.uitest.converter.StepExecutionResultConverter;
import com.example.uitest.entity.StepBatchResultEntity;
import com.example.uitest.entity.StepExecutionResultEntity;
import com.example.uitest.mapper.StepBatchResultMapper;
import com.example.uitest.mapper.StepExecutionResultMapper;
import com.example.uitest.model.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * 步骤批量执行服务 - 数据库版本
 */
@Service
public class StepBatchExecuteServiceDB extends ServiceImpl<StepBatchResultMapper, StepBatchResultEntity> {

    @Autowired
    private StepBatchResultMapper stepBatchResultMapper;

    @Autowired
    private StepExecutionResultMapper stepExecutionResultMapper;

    @Autowired
    private StepBatchResultConverter stepBatchResultConverter;

    @Autowired
    private StepExecutionResultConverter stepExecutionResultConverter;

    @Autowired
    private NodeExecutorService nodeExecutorService;

    @Autowired
    private ParameterizedTestCaseService parameterizedTestCaseService;

    /**
     * 批量执行选定的步骤
     */
    @Transactional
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

        // 保存到数据库
        StepBatchResultEntity entity = stepBatchResultConverter.toEntity(batchResult);
        this.save(entity);

        try {
            // 如果是通过步骤索引执行，需要先获取测试用例信息
            String targetURL = request.getTargetURL();
            if (targetURL == null && request.getTestCaseId() != null) {
                ParameterizedTestCase paramTest = parameterizedTestCaseService.getParameterizedTest(request.getTestCaseId());
                if (paramTest != null) {
                    targetURL = paramTest.getTargetURL();
                }
            }

            // 准备执行步骤
            List<TestInstruction> stepsToExecute = prepareSteps(request);
            batchResult.setTotalSteps(stepsToExecute.size());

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

        } catch (Exception e) {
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

        // 更新数据库中的批次结果
        updateBatchResultInDatabase(batchResult);

        return batchResult;
    }

    /**
     * 异步批量执行步骤
     */
    @Async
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
                ParameterizedTestCase paramTest = parameterizedTestCaseService.getParameterizedTest(request.getTestCaseId());
                if (paramTest != null && paramTest.getTemplateSteps() != null) {
                    // 根据索引获取步骤
                    for (Integer index : request.getStepIndexes()) {
                        if (index >= 0 && index < paramTest.getTemplateSteps().size()) {
                            TestInstruction step = paramTest.getTemplateSteps().get(index);
                            steps.add(step);
                        }
                    }
                }
            } catch (Exception e) {
                // 记录错误日志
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
                List<ParameterizedTestCase> tests = parameterizedTestCaseService.getAllParameterizedTests();
                for (ParameterizedTestCase test : tests) {
                    for (TestDataset dataset : test.getDatasets()) {
                        if (dataset.getId().equals(request.getDatasetId())) {
                            parameters.putAll(dataset.getParameters());
                            break;
                        }
                    }
                }
            } catch (Exception e) {
                // 记录警告日志
            }
        }

        // 然后覆盖请求中的参数
        if (request.getParameters() != null) {
            parameters.putAll(request.getParameters());
        }

        return parameters;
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
            List<ParameterizedTestCase> tests = parameterizedTestCaseService.getAllParameterizedTests();
            for (ParameterizedTestCase test : tests) {
                for (TestDataset dataset : test.getDatasets()) {
                    if (dataset.getId().equals(datasetId)) {
                        return dataset.getName();
                    }
                }
            }
        } catch (Exception e) {
            // 记录警告日志
        }
        return datasetId; // 如果找不到，返回ID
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
            // 执行测试用例（所有步骤在同一个浏览器会话中）
            ExecutionResult executionResult = nodeExecutorService.executeTestCase(testCase, null);

            // 解析结果并转换为StepExecutionResult列表
            List<StepExecutionResult> stepResults = convertExecutionResultToStepResults(executionResult, steps, batchResult);
            batchResult.setStepResults(stepResults);

            // 设置截图和报告路径
            if (executionResult.getScreenshotPath() != null) {
                batchResult.getScreenshotPaths().add(executionResult.getScreenshotPath());
            }
            if (executionResult.getHtmlReportPath() != null) {
                batchResult.setHtmlReportPath(executionResult.getHtmlReportPath());
            }

        } catch (Exception e) {
            batchResult.setErrorMessage(e.getMessage());
            // 为所有步骤创建失败结果
            List<StepExecutionResult> stepResults = new ArrayList<>();
            for (int i = 0; i < steps.size(); i++) {
                StepExecutionResult stepResult = new StepExecutionResult();
                stepResult.setStepIndex(i);
                stepResult.setStepDescription(steps.get(i).getStepDescription());
                stepResult.setStatus("FAILED");
                stepResult.setErrorMessage(e.getMessage());
                stepResult.setStartTime(System.currentTimeMillis());
                stepResult.setEndTime(System.currentTimeMillis());
                stepResult.setDuration(0L);
                stepResult.setBatchId(batchResult.getBatchId());
                stepResults.add(stepResult);
            }
            batchResult.setStepResults(stepResults);
        }
    }

    /**
     * 将ExecutionResult转换为StepExecutionResult列表
     */
    private List<StepExecutionResult> convertExecutionResultToStepResults(
            ExecutionResult executionResult,
            List<TestInstruction> steps,
            StepBatchResult batchResult) {

        List<StepExecutionResult> stepResults = new ArrayList<>();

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
                stepResult.setBatchId(batchResult.getBatchId());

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

                stepResults.add(stepResult);
            }
        } else {
            // 处理失败情况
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
                    stepResult.setBatchId(batchResult.getBatchId());
                    stepResults.add(stepResult);
                }
            }

            // 为成功执行的步骤创建结果
            int failedIndex = executionResult.getFailedSteps().isEmpty() ?
                steps.size() :
                executionResult.getFailedSteps().get(0).getExecutionIndex() - 1;

            for (int i = 0; i < Math.min(failedIndex, steps.size()); i++) {
                final int currentIndex = i;
                if (!stepResults.stream()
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
                    stepResult.setBatchId(batchResult.getBatchId());
                    stepResults.add(stepResult);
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
                stepResult.setBatchId(batchResult.getBatchId());
                stepResults.add(stepResult);
            }
        }

        return stepResults;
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
     * 更新数据库中的批次结果
     */
    @Transactional
    public void updateBatchResultInDatabase(StepBatchResult batchResult) {
        // 更新批次结果
        StepBatchResultEntity batchEntity = stepBatchResultConverter.toEntity(batchResult);
        this.updateById(batchEntity);

        // 删除旧的步骤执行结果
        stepExecutionResultMapper.delete(
            new QueryWrapper<StepExecutionResultEntity>()
                .eq("batch_id", batchResult.getBatchId())
        );

        // 保存新的步骤执行结果
        if (batchResult.getStepResults() != null && !batchResult.getStepResults().isEmpty()) {
            for (StepExecutionResult stepResult : batchResult.getStepResults()) {
                stepResult.setBatchId(batchResult.getBatchId());
                StepExecutionResultEntity stepEntity = stepExecutionResultConverter.toEntity(stepResult);
                stepExecutionResultMapper.insert(stepEntity);
            }
        }
    }

    /**
     * 获取批次执行结果
     */
    public StepBatchResult getBatchResult(String batchId) {
        StepBatchResultEntity entity = this.getById(batchId);
        if (entity == null) {
            return null;
        }

        StepBatchResult batchResult = stepBatchResultConverter.toModel(entity);

        // 加载步骤执行结果
        List<StepExecutionResultEntity> stepEntities = stepExecutionResultMapper.selectList(
            new QueryWrapper<StepExecutionResultEntity>()
                .eq("batch_id", batchId)
                .orderByAsc("step_index")
        );
        if (stepEntities != null && !stepEntities.isEmpty()) {
            batchResult.setStepResults(stepExecutionResultConverter.toModelList(stepEntities));
        }

        return batchResult;
    }

    /**
     * 获取所有批次执行结果
     */
    public List<StepBatchResult> getAllBatchResults() {
        List<StepBatchResultEntity> entities = this.list(
            new QueryWrapper<StepBatchResultEntity>()
                .orderByDesc("create_time")
        );

        List<StepBatchResult> results = stepBatchResultConverter.toModelList(entities);

        // 为每个结果加载步骤执行结果（可选，根据性能需求决定）
        // for (StepBatchResult result : results) {
        //     List<StepExecutionResultEntity> stepEntities = stepExecutionResultMapper.selectList(
        //         new QueryWrapper<StepExecutionResultEntity>()
        //             .eq("batch_id", result.getBatchId())
        //             .orderByAsc("step_index")
        //     );
        //     if (stepEntities != null && !stepEntities.isEmpty()) {
        //         result.setStepResults(stepExecutionResultConverter.toModelList(stepEntities));
        //     }
        // }

        return results;
    }

    /**
     * 删除批次结果
     */
    @Transactional
    public boolean deleteBatchResult(String batchId) {
        // 删除步骤执行结果
        stepExecutionResultMapper.delete(
            new QueryWrapper<StepExecutionResultEntity>()
                .eq("batch_id", batchId)
        );

        // 删除批次结果
        return this.removeById(batchId);
    }

    /**
     * 清理已完成的批次（保留最近7天的记录）
     */
    @Transactional
    public void cleanupOldBatches() {
        // 计算7天前的时间戳
        long sevenDaysAgo = System.currentTimeMillis() - (7 * 24 * 60 * 60 * 1000L);

        // 查找需要删除的批次
        List<StepBatchResultEntity> oldBatches = this.list(
            new QueryWrapper<StepBatchResultEntity>()
                .lt("start_time", sevenDaysAgo)
                .in("status", Arrays.asList("COMPLETED", "FAILED", "CANCELLED"))
        );

        for (StepBatchResultEntity batch : oldBatches) {
            // 删除步骤执行结果
            stepExecutionResultMapper.delete(
                new QueryWrapper<StepExecutionResultEntity>()
                    .eq("batch_id", batch.getBatchId())
            );
            // 删除批次结果
            this.removeById(batch.getBatchId());
        }
    }
}