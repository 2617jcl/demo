package com.example.uitest.converter;

import com.example.uitest.entity.TestInstructionEntity;
import com.example.uitest.model.TestInstruction;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/**
 * TestInstruction实体与模型转换器
 */
@Component
public class TestInstructionConverter {

    /**
     * Entity转Model
     */
    public TestInstruction toModel(TestInstructionEntity entity) {
        if (entity == null) {
            return null;
        }

        TestInstruction model = new TestInstruction();
        model.setStepIndex(entity.getStepIndex());
        model.setAction(entity.getAction());
        model.setTarget(entity.getTarget());
        model.setValue(entity.getValue());
        model.setStepDescription(entity.getStepDescription());
        model.setSubStepIndex(0); // 默认值

        return model;
    }

    /**
     * Model转Entity
     * 注意：需要额外提供testCaseId参数
     */
    public TestInstructionEntity toEntity(TestInstruction model, String testCaseId) {
        if (model == null) {
            return null;
        }

        TestInstructionEntity entity = new TestInstructionEntity();
        entity.setTestCaseId(testCaseId);
        entity.setStepIndex(model.getStepIndex());
        entity.setAction(model.getAction());
        entity.setTarget(model.getTarget());
        entity.setValue(model.getValue());
        entity.setStepDescription(model.getStepDescription());

        return entity;
    }

    /**
     * Entity列表转Model列表
     */
    public List<TestInstruction> toModelList(List<TestInstructionEntity> entityList) {
        if (entityList == null) {
            return null;
        }
        return entityList.stream()
                .map(this::toModel)
                .collect(Collectors.toList());
    }

    /**
     * Model列表转Entity列表
     * 需要提供testCaseId参数
     */
    public List<TestInstructionEntity> toEntityList(List<TestInstruction> modelList, String testCaseId) {
        if (modelList == null) {
            return null;
        }
        return modelList.stream()
                .map(model -> toEntity(model, testCaseId))
                .collect(Collectors.toList());
    }
}