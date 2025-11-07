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
 * 参数化测试服务
 */
@Service
public class ParameterizedTestService {

    private static final Logger logger = LoggerFactory.getLogger(ParameterizedTestService.class);

    // 内存存储（生产环境应使用数据库）
    private final Map<String, ParameterizedTestCase> parameterizedTestCases = new ConcurrentHashMap<>();
    private final Map<String, TestDataset> datasets = new ConcurrentHashMap<>();
    private final NodeExecutorService executorService;

    public ParameterizedTestService(NodeExecutorService executorService) {
        this.executorService = executorService;
    }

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
        paramTest.setTargetURL(templateTestCase.getTargetURL());
        paramTest.setDescription("由测试用例创建的参数化测试");
        paramTest.setTemplateSteps(templateTestCase.getSteps());
        paramTest.setDatasets(new ArrayList<>());

        parameterizedTestCases.put(id, paramTest);

        logger.info("创建参数化测试用例: {}", paramTest.getName());
        return paramTest;
    }

    /**
     * 添加测试数据集
     */
    public TestDataset addDataset(String testId, TestDataset dataset) {
        ParameterizedTestCase test = parameterizedTestCases.get(testId);
        if (test == null) {
            throw new IllegalArgumentException("测试用例不存在: " + testId);
        }

        dataset.setId(UUID.randomUUID().toString());
        dataset.setTestCaseId(testId);
        datasets.put(dataset.getId(), dataset);

        test.getDatasets().add(dataset);
        logger.info(test.getDatasets().toString());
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
     * 执行参数化测试
     */
    public Map<String, Object> executeParameterizedTest(String testId, boolean stopOnFailure) {
        ParameterizedTestCase paramTest = parameterizedTestCases.get(testId);
        if (paramTest == null) {
            throw new IllegalArgumentException("参数化测试不存在: " + testId);
        }

        logger.info("开始执行参数化测试: {}, 数据集数量: {}",
                   paramTest.getName(), paramTest.getDatasets().size());

        List<ExecutionResult> results = new ArrayList<>();
        Map<String, Object> summary = new HashMap<>();
        int totalDatasets = paramTest.getDatasets().size();
        int passedDatasets = 0;
        int failedDatasets = 0;

        // 如果没有数据集，创建一个默认数据集执行基本测试
        if (totalDatasets == 0) {
            logger.info("没有数据集，执行基本测试");
            TestCase basicTestCase = new TestCase();
            basicTestCase.setId(paramTest.getId());
            basicTestCase.setName(paramTest.getName());
            basicTestCase.setTargetURL(paramTest.getTargetURL());
            basicTestCase.setSteps(paramTest.getTemplateSteps());
            basicTestCase.setStopOnFailure(stopOnFailure);

            ExecutionResult result = executorService.executeTestCase(basicTestCase, null);
            result.setDatasetName("默认执行");
            result.setDatasetId("default");

            results.add(result);

            if (result.getStatus().equals("SUCCESS")) {
                passedDatasets++;
            } else {
                failedDatasets++;
                if (stopOnFailure) {
                    logger.warn("基本测试失败，停止执行");
                }
            }
            totalDatasets = 1;
        }

        // 执行每个数据集
        for (TestDataset dataset : paramTest.getDatasets()) {
            if (!dataset.isActive()) {
                logger.info("测试集未激活");
                continue;
            }

            logger.info("执行数据集: {}", dataset.getName());

            // 生成实际的测试用例
            TestCase actualTestCase = paramTest.generateTestCase(dataset);

            // 执行测试
            ExecutionResult result = executorService.executeTestCase(actualTestCase, null);
            result.setDatasetName(dataset.getName());
            result.setDatasetId(dataset.getId());

            results.add(result);

            if (result.getStatus().equals("SUCCESS")) {
                passedDatasets++;
            } else {
                failedDatasets++;
                if (stopOnFailure) {
                    logger.warn("数据集 {} 执行失败，停止后续执行", dataset.getName());
                    break;
                }
            }
        }

        // 生成汇总报告
        summary.put("testName", paramTest.getName());
        summary.put("totalDatasets", totalDatasets);
        summary.put("passedDatasets", passedDatasets);
        summary.put("failedDatasets", failedDatasets);
        summary.put("successRate", totalDatasets > 0 ?
                   (passedDatasets * 100.0 / totalDatasets) : 0);

        Map<String, Object> response = new HashMap<>();
        response.put("summary", summary);
        response.put("results", results);
        response.put("parameterizedTestId", testId);
        response.put("timestamp", new Date());

        return response;
    }

    /**
     * 异步执行参数化测试
     */
    public CompletableFuture<Map<String, Object>> executeParameterizedTestAsync(
            String testId, boolean stopOnFailure) {
        return CompletableFuture.supplyAsync(() ->
            executeParameterizedTest(testId, stopOnFailure)
        );
    }

    /**
     * 获取所有参数化测试用例
     */
    public List<ParameterizedTestCase> getAllParameterizedTests() {
        return new ArrayList<>(parameterizedTestCases.values());
    }

    /**
     * 获取参数化测试详情
     */
    public ParameterizedTestCase getParameterizedTest(String testId) {
        return parameterizedTestCases.get(testId);
    }

    /**
     * 更新数据集
     */
    public TestDataset updateDataset(String datasetId, TestDataset updatedDataset) {
        TestDataset existing = datasets.get(datasetId);
        if (existing == null) {
            throw new IllegalArgumentException("数据集不存在: " + datasetId);
        }

        existing.setName(updatedDataset.getName());
        existing.setDescription(updatedDataset.getDescription());
        existing.setParameters(updatedDataset.getParameters());
        existing.setActive(updatedDataset.isActive());
        existing.setUpdateTime(java.time.LocalDateTime.now());

        return existing;
    }

    /**
     * 删除数据集
     */
    public void deleteDataset(String datasetId) {
        TestDataset dataset = datasets.remove(datasetId);
        if (dataset != null) {
            ParameterizedTestCase test = parameterizedTestCases.get(dataset.getTestCaseId());
            if (test != null) {
                test.getDatasets().removeIf(d -> d.getId().equals(datasetId));
            }
        }
    }

    /**
     * 删除参数化测试
     */
    public void deleteParameterizedTest(String testId) {
        ParameterizedTestCase test = parameterizedTestCases.remove(testId);
        if (test != null) {
            // 删除相关的数据集
            for (TestDataset dataset : test.getDatasets()) {
                datasets.remove(dataset.getId());
            }
        }
    }

    /**
     * 根据ID获取数据集
     */
    public TestDataset getDatasetById(String datasetId) {
        return datasets.get(datasetId);
    }

    /**
     * 执行单个步骤
     */
    public Map<String, Object> executeStep(String testId, TestInstruction step, String datasetId) {
        ParameterizedTestCase paramTest = parameterizedTestCases.get(testId);
        if (paramTest == null) {
            throw new IllegalArgumentException("参数化测试不存在: " + testId);
        }

        // 获取数据集
        TestDataset dataset = null;
        if (datasetId != null) {
            dataset = datasets.get(datasetId);
        } else if (paramTest.getDatasets().size() > 0) {
            // 使用第一个数据集
            dataset = paramTest.getDatasets().get(0);
        }

        logger.info("执行单个步骤: {}, 使用数据集: {}", step.getAction(), dataset != null ? dataset.getName() : null);

        // 创建测试用例
        TestCase testCase = new TestCase();
        testCase.setId(testId);
        testCase.setName(paramTest.getName());
        testCase.setTargetURL(paramTest.getTargetURL());
        testCase.getSteps().add(step);

        // 如果有数据集，替换占位符
        if (dataset != null) {
            testCase = paramTest.generateTestCase(dataset);
        }

        // 执行步骤
        try {
            ExecutionResult result = executorService.executeTestCase(testCase, null);
            result.setDatasetName(dataset != null ? dataset.getName() : "默认执行");
            result.setDatasetId(dataset != null ? dataset.getId() : "default");

            // 获取步骤描述
            String stepDesc = step.getStepDescription() != null ? step.getStepDescription() : step.getTarget();

            return Map.of(
                "status", result.getStatus(),
                "step", stepDesc,
                "duration", result.getDuration(),
                "timestamp", new Date().toString(),
                "datasetName", result.getDatasetName()
            );
        } catch (Exception e) {
            logger.error("步骤执行失败", e);
            // 获取步骤描述
          String stepDesc = step.getStepDescription() != null ? step.getStepDescription() : step.getTarget();

          return Map.of(
                "status", "FAIL",
                "step", stepDesc,
                "error", e.getMessage(),
                "timestamp", new Date().toString(),
                "datasetName", dataset != null ? dataset.getName() : "默认执行"
            );
        }
    }
}