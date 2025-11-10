package com.example.uitest.converter;

import com.example.uitest.entity.TestCaseEntity;
import com.example.uitest.model.TestCase;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * TestCase实体与模型转换器
 */
@Component
public class TestCaseConverter {

    /**
     * Entity转Model
     */
    public TestCase toModel(TestCaseEntity entity) {
        if (entity == null) {
            return null;
        }

        TestCase model = new TestCase();
        model.setId(entity.getId());
        model.setName(entity.getName());
        model.setCaseId(entity.getCaseId());
        model.setCaseName(entity.getCaseName());
        model.setModule(entity.getModule());
        model.setPriority(entity.getPriority());
        model.setTargetURL(entity.getTargetUrl());
        model.setStopOnFailure(entity.getStopOnFailure() != null ? entity.getStopOnFailure() : true);
        model.setSteps(new ArrayList<>()); // 需要单独加载

        return model;
    }

    /**
     * Model转Entity
     */
    public TestCaseEntity toEntity(TestCase model) {
        if (model == null) {
            return null;
        }

        TestCaseEntity entity = new TestCaseEntity();
        entity.setId(model.getId());
        entity.setName(model.getName());
        entity.setCaseId(model.getCaseId());
        entity.setCaseName(model.getCaseName());
        entity.setModule(model.getModule());
        entity.setPriority(model.getPriority());
        entity.setTargetUrl(model.getTargetURL());
        entity.setStopOnFailure(model.isStopOnFailure());

        return entity;
    }

    /**
     * Entity列表转Model列表
     */
    public List<TestCase> toModelList(List<TestCaseEntity> entityList) {
        if (entityList == null) {
            return null;
        }
        return entityList.stream()
                .map(this::toModel)
                .collect(Collectors.toList());
    }

    /**
     * Model列表转Entity列表
     */
    public List<TestCaseEntity> toEntityList(List<TestCase> modelList) {
        if (modelList == null) {
            return null;
        }
        return modelList.stream()
                .map(this::toEntity)
                .collect(Collectors.toList());
    }
}