package com.example.uitest.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.uitest.converter.ParameterizedTestCaseConverter;
import com.example.uitest.converter.TestDatasetsConverter;
import com.example.uitest.converter.TestCaseConverter;
import com.example.uitest.converter.TestInstructionConverter;
import com.example.uitest.entity.ParameterizedTestCaseEntity;
import com.example.uitest.entity.TestDatasetsEntity;
import com.example.uitest.entity.TestInstructionEntity;
import com.example.uitest.mapper.ParameterizedTestCaseMapper;
import com.example.uitest.mapper.TestDatasetsMapper;
import com.example.uitest.mapper.TestInstructionMapper;
import com.example.uitest.model.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * 参数化测试服务 - 数据库版本
 */
@Service
public class ParameterizedTestCaseService extends ServiceImpl<ParameterizedTestCaseMapper, ParameterizedTestCaseEntity> {

    @Autowired
    private ParameterizedTestCaseMapper parameterizedTestCaseMapper;

    @Autowired
    private TestDatasetsMapper testDatasetsMapper;

    @Autowired
    private TestInstructionMapper testInstructionMapper;

    @Autowired
    private ParameterizedTestCaseConverter parameterizedTestCaseConverter;

    @Autowired
    private TestDatasetsConverter testDatasetsConverter;

    @Autowired
    private TestCaseConverter testCaseConverter;

    @Autowired
    private TestInstructionConverter testInstructionConverter;

    @Autowired
    private NodeExecutorService executorService;

    /**
     * 创建参数化测试用例
     */
    @Transactional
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
        paramTest.setCreateTime(LocalDateTime.now());
        paramTest.setUpdateTime(LocalDateTime.now());

        // 保存到数据库
        ParameterizedTestCaseEntity entity = parameterizedTestCaseConverter.toEntity(paramTest);
        this.save(entity);

        // 保存模板步骤到test_instructions表
        if (templateTestCase.getSteps() != null && !templateTestCase.getSteps().isEmpty()) {
            for (TestInstruction step : templateTestCase.getSteps()) {
                TestInstructionEntity stepEntity = testInstructionConverter.toEntity(step, id);
                testInstructionMapper.insert(stepEntity);
            }
        }

        return paramTest;
    }

    /**
     * 添加测试数据集
     */
    @Transactional
    public TestDataset addDataset(String testId, TestDataset dataset) {
        // 验证测试用例是否存在
        ParameterizedTestCaseEntity testEntity = this.getById(testId);
        if (testEntity == null) {
            throw new IllegalArgumentException("测试用例不存在: " + testId);
        }

        dataset.setId(UUID.randomUUID().toString());
        dataset.setTestCaseId(testId);
        dataset.setCreateTime(LocalDateTime.now());
        dataset.setUpdateTime(LocalDateTime.now());

        // 保存到数据库
        TestDatasetsEntity entity = testDatasetsConverter.toEntity(dataset);
        testDatasetsMapper.insert(entity);

        return dataset;
    }

    /**
     * 批量添加测试数据集（从表格数据）
     */
    @Transactional
    public List<TestDataset> addDatasetsFromTable(String testId, List<Map<String, Object>> tableData) {
        List<TestDataset> result = new ArrayList<>();

        for (int i = 0; i < tableData.size(); i++) {
            Map<String, Object> data = tableData.get(i);
            TestDataset dataset = new TestDataset();
            dataset.setName("数据集 " + (i + 1));
            dataset.setDescription("从表格导入的第 " + (i + 1) + " 行数据");
            dataset.setParameters(data);
            dataset.setActive(true);

            result.add(addDataset(testId, dataset));
        }

        return result;
    }

    /**
     * 获取所有参数化测试用例
     */
    public List<ParameterizedTestCase> getAllParameterizedTests() {
        List<ParameterizedTestCaseEntity> entities = this.list();
        List<ParameterizedTestCase> paramTests = parameterizedTestCaseConverter.toModelList(entities);

        // 加载每个测试的模板步骤和数据集
        for (ParameterizedTestCase paramTest : paramTests) {
            // 加载模板步骤
            List<TestInstructionEntity> instructionEntities = testInstructionMapper.selectList(
                new QueryWrapper<TestInstructionEntity>()
                    .eq("test_case_id", paramTest.getId())
                    .orderByAsc("step_index")
            );
            if (instructionEntities != null && !instructionEntities.isEmpty()) {
                paramTest.setTemplateSteps(testInstructionConverter.toModelList(instructionEntities));
            } else {
                paramTest.setTemplateSteps(new ArrayList<>());
            }

            // 加载数据集
            List<TestDatasetsEntity> datasetEntities = testDatasetsMapper.selectList(
                new QueryWrapper<TestDatasetsEntity>()
                    .eq("param_test_case_id", paramTest.getId())
                    .orderByAsc("create_time")
            );
            if (datasetEntities != null && !datasetEntities.isEmpty()) {
                paramTest.setDatasets(testDatasetsConverter.toModelList(datasetEntities));
            } else {
                paramTest.setDatasets(new ArrayList<>());
            }
        }

        return paramTests;
    }

    /**
     * 获取参数化测试详情
     */
    public ParameterizedTestCase getParameterizedTest(String testId) {
        ParameterizedTestCaseEntity entity = this.getById(testId);
        if (entity == null) {
            return null;
        }

        ParameterizedTestCase paramTest = parameterizedTestCaseConverter.toModel(entity);

        // 加载模板步骤
        List<TestInstructionEntity> instructionEntities = testInstructionMapper.selectList(
            new QueryWrapper<TestInstructionEntity>()
                .eq("test_case_id", testId)
                .orderByAsc("step_index")
        );
        if (instructionEntities != null && !instructionEntities.isEmpty()) {
            paramTest.setTemplateSteps(testInstructionConverter.toModelList(instructionEntities));
        } else {
            paramTest.setTemplateSteps(new ArrayList<>());
        }

        // 加载数据集
        List<TestDatasetsEntity> datasetEntities = testDatasetsMapper.selectList(
            new QueryWrapper<TestDatasetsEntity>()
                .eq("param_test_case_id", testId)
                .orderByAsc("create_time")
        );
        if (datasetEntities != null && !datasetEntities.isEmpty()) {
            paramTest.setDatasets(testDatasetsConverter.toModelList(datasetEntities));
        } else {
            paramTest.setDatasets(new ArrayList<>());
        }

        return paramTest;
    }

    /**
     * 更新数据集
     */
    @Transactional
    public TestDataset updateDataset(String datasetId, TestDataset updatedDataset) {
        TestDatasetsEntity existing = testDatasetsMapper.selectById(datasetId);
        if (existing == null) {
            throw new IllegalArgumentException("数据集不存在: " + datasetId);
        }

        existing.setName(updatedDataset.getName());
        existing.setDescription(updatedDataset.getDescription());
        existing.setParameters(testDatasetsConverter.toEntity(updatedDataset).getParameters());
        existing.setIsActive(updatedDataset.isActive());
        existing.setUpdateTime(LocalDateTime.now());

        testDatasetsMapper.updateById(existing);

        return testDatasetsConverter.toModel(existing);
    }

    /**
     * 删除数据集
     */
    @Transactional
    public void deleteDataset(String datasetId) {
        testDatasetsMapper.deleteById(datasetId);
    }

    /**
     * 删除参数化测试
     */
    @Transactional
    public void deleteParameterizedTest(String testId) {
        // 删除相关的数据集
        testDatasetsMapper.delete(
            new QueryWrapper<TestDatasetsEntity>()
                .eq("param_test_case_id", testId)
        );

        // 删除相关的模板步骤
        testInstructionMapper.delete(
            new QueryWrapper<TestInstructionEntity>()
                .eq("test_case_id", testId)
        );

        // 删除参数化测试
        this.removeById(testId);
    }

    /**
     * 根据ID获取数据集
     */
    public TestDataset getDatasetById(String datasetId) {
        TestDatasetsEntity entity = testDatasetsMapper.selectById(datasetId);
        return entity != null ? testDatasetsConverter.toModel(entity) : null;
    }

    /**
     * 执行单个步骤
     */
    public Map<String, Object> executeStep(String testId, TestInstruction step, String datasetId) {
        ParameterizedTestCase paramTest = getParameterizedTest(testId);
        if (paramTest == null) {
            throw new IllegalArgumentException("参数化测试不存在: " + testId);
        }

        // 获取数据集
        TestDataset dataset = null;
        if (datasetId != null) {
            dataset = getDatasetById(datasetId);
        } else if (paramTest.getDatasets().size() > 0) {
            // 使用第一个数据集
            dataset = paramTest.getDatasets().get(0);
        }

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

    /**
     * 执行参数化测试
     */
    public Map<String, Object> executeParameterizedTest(String testId, boolean stopOnFailure) {
        ParameterizedTestCase paramTest = getParameterizedTest(testId);
        if (paramTest == null) {
            throw new IllegalArgumentException("参数化测试不存在: " + testId);
        }

        List<ExecutionResult> results = new ArrayList<>();
        Map<String, Object> summary = new HashMap<>();
        int totalDatasets = paramTest.getDatasets().size();
        int passedDatasets = 0;
        int failedDatasets = 0;

        // 如果没有数据集，创建一个默认数据集执行基本测试
        if (totalDatasets == 0) {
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
                    // 停止执行
                }
            }
            totalDatasets = 1;
        }

        // 执行每个数据集
        for (TestDataset dataset : paramTest.getDatasets()) {
            if (!dataset.isActive()) {
                continue;
            }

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
}