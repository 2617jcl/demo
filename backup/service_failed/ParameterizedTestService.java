package com.example.uitest.service;

import com.example.uitest.entity.ParameterizedTestCase;
import com.example.uitest.entity.TestDataset;
import com.example.uitest.entity.TestInstruction;
import com.example.uitest.mapper.ParameterizedTestCaseMapper;
import com.example.uitest.mapper.TestDatasetMapper;
import com.example.uitest.mapper.TestInstructionMapper;
import com.example.uitest.model.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * 参数化测试服务（数据库版本）
 */
@Service
@Transactional(rollbackFor = Exception.class)
public class ParameterizedTestService {

    private static final Logger logger = LoggerFactory.getLogger(ParameterizedTestService.class);

    @Autowired
    private ParameterizedTestCaseMapper paramTestMapper;

    @Autowired
    private TestInstructionMapper instructionMapper;

    @Autowired
    private TestDatasetMapper datasetMapper;

    @Autowired
    private NodeExecutorService executorService;

    /**
     * 创建参数化测试用例
     */
    public ParameterizedTestCase createParameterizedTest(TestCase templateTestCase) {
        String id = UUID.randomUUID().toString();

        // 将普通测试用例转换为参数化测试用例
        ParameterizedTestCase paramTest = new ParameterizedTestCase();
        paramTest.setId(id);

        // 优先使用name字段，如果没有则使用caseName
        String testName = templateTestCase.getName() != null ?
                templateTestCase.getName() :
                (templateTestCase.getCaseName() != null ?
                        templateTestCase.getCaseName() :
                        "未命名测试");

        paramTest.setName(testName + " (参数化)");
        paramTest.setTargetUrl(templateTestCase.getTargetUrl());
        paramTest.setDescription("由测试用例创建的参数化测试");

        // 保存到数据库
        paramTestMapper.insert(paramTest);

        // 保存测试步骤
        if (templateTestCase.getSteps() != null && !templateTestCase.getSteps().isEmpty()) {
            List<TestInstruction> instructions = new ArrayList<>();
            for (int i = 0; i < templateTestCase.getSteps().size(); i++) {
                TestInstruction modelStep = templateTestCase.getSteps().get(i);
                TestInstruction instruction = new TestInstruction();
                instruction.setTestCaseId(id);
                instruction.setStepIndex(i);
                instruction.setAction(modelStep.getAction());
                instruction.setTarget(modelStep.getTarget());
                instruction.setValue(modelStep.getValue());
                instruction.setXpath(modelStep.getXpath());
                instruction.setStepDescription(modelStep.getStepDescription());
                instructions.add(instruction);
            }
            instructionMapper.batchInsert(instructions);
        }

        logger.info("创建参数化测试用例: {}", paramTest.getName());
        return paramTest;
    }

    /**
     * 添加测试数据集
     */
    public TestDataset addDataset(String testId, TestDataset dataset) {
        // 检查测试用例是否存在
        ParameterizedTestCase test = paramTestMapper.selectById(testId);
        if (test == null) {
            throw new IllegalArgumentException("测试用例不存在: " + testId);
        }

        dataset.setId(UUID.randomUUID().toString());
        dataset.setParamTestCaseId(testId);
        dataset.setIsActive(true);

        // 保存到数据库
        datasetMapper.insert(dataset);

        logger.info("添加测试数据集: {} 到测试: {}", dataset.getName(), test.getName());
        return dataset;
    }

    /**
     * 批量添加测试数据集（从表格数据）
     */
    public List<TestDataset> addDatasetsFromTable(String testId, List<Map<String, Object>> tableData) {
        List<TestDataset> result = new ArrayList<>();

        for (int i = 0; i < tableData.size(); i++) {
            Map<String, Object> data = tableData.get(i);
            TestDataset dataset = new TestDataset();
            dataset.setName("数据集 " + (i + 1));
            dataset.setDescription("从表格导入的第 " + (i + 1) + " 行数据");
            dataset.setParameters(data);

            result.add(addDataset(testId, dataset));
        }

        return result;
    }

    /**
     * 获取所有参数化测试用例
     */
    public List<ParameterizedTestCase> getAllParameterizedTests() {
        List<ParameterizedTestCase> testCases = paramTestMapper.selectList(null);

        // 为每个测试用例加载指令
        for (ParameterizedTestCase testCase : testCases) {
            List<TestInstruction> instructions = instructionMapper.selectByTestCaseId(testCase.getId());
            testCase.setTemplateInstructions(instructions);
        }

        return testCases;
    }

    /**
     * 根据ID获取参数化测试用例
     */
    public ParameterizedTestCase getParameterizedTest(String testId) {
        ParameterizedTestCase testCase = paramTestMapper.selectById(testId);
        if (testCase == null) {
            return null;
        }

        // 加载测试指令
        List<TestInstruction> instructions = instructionMapper.selectByTestCaseId(testId);
        testCase.setTemplateInstructions(instructions);

        return testCase;
    }

    /**
     * 更新测试步骤
     */
    public void updateTestStep(String testId, int stepIndex, TestInstruction step) {
        step.setTestCaseId(testId);
        step.setStepIndex(stepIndex);
        instructionMapper.updateById(step);
    }

    /**
     * 获取数据集
     */
    public TestDataset getDatasetById(String datasetId) {
        return datasetMapper.selectById(datasetId);
    }

    /**
     * 更新数据集
     */
    public void updateDataset(String datasetId, TestDataset dataset) {
        dataset.setId(datasetId);
        datasetMapper.updateById(dataset);
    }

    /**
     * 删除数据集
     */
    public void deleteDataset(String datasetId) {
        datasetMapper.deleteById(datasetId);
    }

    /**
     * 删除参数化测试用例
     */
    public void deleteParameterizedTest(String testId) {
        // 删除相关的指令
        instructionMapper.deleteByTestCaseId(testId);

        // 删除相关的数据集
        List<TestDataset> datasets = datasetMapper.selectActiveByParamTestCaseId(testId);
        for (TestDataset dataset : datasets) {
            datasetMapper.deleteById(dataset.getId());
        }

        // 删除测试用例
        paramTestMapper.deleteById(testId);
    }

    /**
     * 执行参数化测试
     */
    public Map<String, Object> executeParameterizedTest(String testId, boolean stopOnFailure) {
        // 获取测试用例
        ParameterizedTestCase testCase = getParameterizedTest(testId);
        if (testCase == null) {
            throw new RuntimeException("参数化测试不存在: " + testId);
        }

        // 获取激活的数据集
        List<TestDataset> datasets = datasetMapper.selectActiveByParamTestCaseId(testId);
        if (datasets.isEmpty()) {
            throw new RuntimeException("测试用例没有激活的数据集");
        }

        // 生成实际测试用例并执行
        List<ExecutionResult> results = new ArrayList<>();
        for (TestDataset dataset : datasets) {
            // 生成带参数的测试用例
            TestCase actualTestCase = generateTestCase(testCase, dataset);

            // 执行测试
            ExecutionResult result = executorService.executeTest(actualTestCase);
            results.add(result);

            // 如果失败且需要停止
            if (stopOnFailure && !"SUCCESS".equals(result.getStatus())) {
                break;
            }
        }

        // 构建返回结果
        Map<String, Object> response = new HashMap<>();
        response.put("testId", testId);
        response.put("testName", testCase.getName());
        response.put("totalExecutions", results.size());
        response.put("successCount", (int) results.stream().mapToLong(r ->
                "SUCCESS".equals(r.getStatus()) ? 1 : 0).sum());
        response.put("failureCount", (int) results.stream().mapToLong(r ->
                !"SUCCESS".equals(r.getStatus()) ? 1 : 0).sum());
        response.put("results", results);

        return response;
    }

    /**
     * 异步执行参数化测试
     */
    @Async("taskExecutor")
    public CompletableFuture<Map<String, Object>> executeParameterizedTestAsync(String testId, boolean stopOnFailure) {
        Map<String, Object> result = executeParameterizedTest(testId, stopOnFailure);
        return CompletableFuture.completedFuture(result);
    }

    /**
     * 生成带参数的测试用例
     */
    private TestCase generateTestCase(ParameterizedTestCase paramTest, TestDataset dataset) {
        TestCase testCase = new TestCase();
        testCase.setId(UUID.randomUUID().toString());
        testCase.setName(paramTest.getName() + " - " + dataset.getName());
        testCase.setTargetUrl(replaceParameters(paramTest.getTargetUrl(), dataset.getParameters()));
        testCase.setStopOnFailure(true);

        // 生成测试步骤
        List<TestInstruction> steps = new ArrayList<>();
        for (TestInstruction templateStep : paramTest.getTemplateInstructions()) {
            TestInstruction step = new TestInstruction();
            step.setId(templateStep.getId());
            step.setStepIndex(templateStep.getStepIndex());
            step.setAction(templateStep.getAction());
            step.setTarget(replaceParameters(templateStep.getTarget(), dataset.getParameters()));
            step.setValue(replaceParameters(templateStep.getValue(), dataset.getParameters()));
            step.setXpath(replaceParameters(templateStep.getXpath(), dataset.getParameters()));
            step.setStepDescription(templateStep.getStepDescription());
            steps.add(step);
        }
        testCase.setSteps(steps);

        return testCase;
    }

    /**
     * 替换参数占位符
     */
    private String replaceParameters(String template, Map<String, Object> parameters) {
        if (template == null || parameters == null || parameters.isEmpty()) {
            return template;
        }

        String result = template;
        for (Map.Entry<String, Object> entry : parameters.entrySet()) {
            String placeholder = "${" + entry.getKey() + "}";
            String value = entry.getValue() != null ? entry.getValue().toString() : "";
            result = result.replace(placeholder, value);
        }

        return result;
    }
}