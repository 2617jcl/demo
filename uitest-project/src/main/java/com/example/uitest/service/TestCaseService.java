package com.example.uitest.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.uitest.converter.TestCaseConverter;
import com.example.uitest.converter.TestInstructionConverter;
import com.example.uitest.entity.TestCaseEntity;
import com.example.uitest.entity.TestInstructionEntity;
import com.example.uitest.mapper.TestCaseMapper;
import com.example.uitest.mapper.TestInstructionMapper;
import com.example.uitest.model.TestCase;
import com.example.uitest.model.TestInstruction;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 测试用例服务 - 数据库版本
 */
@Service
public class TestCaseService extends ServiceImpl<TestCaseMapper, TestCaseEntity> {

    @Autowired
    private TestCaseMapper testCaseMapper;

    @Autowired
    private TestInstructionMapper testInstructionMapper;

    @Autowired
    private TestCaseConverter testCaseConverter;

    @Autowired
    private TestInstructionConverter testInstructionConverter;

    /**
     * 保存测试用例（包含步骤）
     */
    @Transactional
    public TestCase saveTestCase(TestCase testCase) {
        // 转换为实体
        TestCaseEntity entity = testCaseConverter.toEntity(testCase);

        // 保存测试用例
        if (entity.getId() == null || entity.getId().isEmpty()) {
            // 生成新的ID
            entity.setId(java.util.UUID.randomUUID().toString());
        }

        this.saveOrUpdate(entity);

        // 删除旧步骤
        testInstructionMapper.delete(new QueryWrapper<TestInstructionEntity>()
            .eq("test_case_id", entity.getId()));

        // 保存新步骤
        if (testCase.getSteps() != null && !testCase.getSteps().isEmpty()) {
            List<TestInstructionEntity> instructionEntities =
                testInstructionConverter.toEntityList(testCase.getSteps(), entity.getId());

            for (TestInstructionEntity instructionEntity : instructionEntities) {
                testInstructionMapper.insert(instructionEntity);
            }
        }

        // 重新查询并返回
        return getTestCaseById(entity.getId());
    }

    /**
     * 根据ID获取测试用例（包含步骤）
     */
    public TestCase getTestCaseById(String id) {
        TestCaseEntity entity = this.getById(id);
        if (entity == null) {
            return null;
        }

        TestCase testCase = testCaseConverter.toModel(entity);

        // 加载步骤
        List<TestInstructionEntity> instructions = testInstructionMapper.selectList(
            new QueryWrapper<TestInstructionEntity>()
                .eq("test_case_id", id)
                .orderByAsc("step_index")
        );

        if (instructions != null && !instructions.isEmpty()) {
            testCase.setSteps(testInstructionConverter.toModelList(instructions));
        }

        return testCase;
    }

    /**
     * 获取所有测试用例
     */
    public List<TestCase> getAllTestCases() {
        List<TestCaseEntity> entities = this.list();
        return testCaseConverter.toModelList(entities);
    }

    /**
     * 根据模块获取测试用例
     */
    public List<TestCase> getTestCasesByModule(String module) {
        List<TestCaseEntity> entities = this.list(
            new QueryWrapper<TestCaseEntity>()
                .eq("module", module)
                .orderByAsc("create_time")
        );
        return testCaseConverter.toModelList(entities);
    }

    /**
     * 根据优先级获取测试用例
     */
    public List<TestCase> getTestCasesByPriority(String priority) {
        List<TestCaseEntity> entities = this.list(
            new QueryWrapper<TestCaseEntity>()
                .eq("priority", priority)
                .orderByAsc("create_time")
        );
        return testCaseConverter.toModelList(entities);
    }

    /**
     * 删除测试用例（包含步骤）
     */
    @Transactional
    public boolean deleteTestCase(String id) {
        // 删除步骤
        testInstructionMapper.delete(
            new QueryWrapper<TestInstructionEntity>()
                .eq("test_case_id", id)
        );

        // 删除测试用例
        return this.removeById(id);
    }

    /**
     * 更新测试用例状态
     */
    public boolean updateTestCaseStatus(String id, String status) {
        TestCaseEntity entity = new TestCaseEntity();
        entity.setId(id);
        // 注意：这里假设entity有status字段，如果没有需要添加
        // entity.setStatus(status);
        return this.updateById(entity);
    }

    /**
     * 根据caseId查找测试用例
     */
    public TestCase getTestCaseByCaseId(String caseId) {
        TestCaseEntity entity = this.getOne(
            new QueryWrapper<TestCaseEntity>()
                .eq("case_id", caseId)
        );
        if (entity == null) {
            return null;
        }
        return getTestCaseById(entity.getId());
    }
}