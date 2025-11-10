package com.example.uitest.converter;

import com.example.uitest.entity.StepExecutionResultEntity;
import com.example.uitest.model.StepExecutionResult;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.ArrayList;

/**
 * StepExecutionResult实体与模型转换器
 */
@Component
public class StepExecutionResultConverter {

    /**
     * Entity转Model
     */
    public StepExecutionResult toModel(StepExecutionResultEntity entity) {
        if (entity == null) {
            return null;
        }

        StepExecutionResult model = new StepExecutionResult();
        model.setStepIndex(entity.getStepIndex());
        model.setStepDescription(entity.getStepDescription());
        model.setAction(entity.getAction());
        model.setTarget(entity.getTarget());
        model.setValue(entity.getValue());
        model.setStatus(entity.getStatus());
        model.setStartTime(entity.getStartTime());
        model.setEndTime(entity.getEndTime());
        model.setDuration(entity.getDuration());
        model.setErrorMessage(entity.getErrorMessage());
        model.setErrorDetails(entity.getErrorDetails());
        model.setRepairSuggestion(entity.getRepairSuggestion());
        model.setScreenshotPath(entity.getScreenshotPath());
        model.setBatchId(entity.getBatchId());

        return model;
    }

    /**
     * Model转Entity
     */
    public StepExecutionResultEntity toEntity(StepExecutionResult model) {
        if (model == null) {
            return null;
        }

        StepExecutionResultEntity entity = new StepExecutionResultEntity();
        entity.setStepIndex(model.getStepIndex());
        entity.setStepDescription(model.getStepDescription());
        entity.setAction(model.getAction());
        entity.setTarget(model.getTarget());
        entity.setValue(model.getValue());
        entity.setStatus(model.getStatus());
        entity.setStartTime(model.getStartTime());
        entity.setEndTime(model.getEndTime());
        entity.setDuration(model.getDuration());
        entity.setErrorMessage(model.getErrorMessage());
        entity.setErrorDetails(model.getErrorDetails());
        entity.setRepairSuggestion(model.getRepairSuggestion());
        entity.setScreenshotPath(model.getScreenshotPath());
        entity.setBatchId(model.getBatchId());

        return entity;
    }

    /**
     * Entity列表转Model列表
     */
    public List<StepExecutionResult> toModelList(List<StepExecutionResultEntity> entityList) {
        if (entityList == null) {
            return null;
        }
        return entityList.stream()
                .map(this::toModel)
                .collect(java.util.stream.Collectors.toList());
    }

    /**
     * Model列表转Entity列表
     */
    public List<StepExecutionResultEntity> toEntityList(List<StepExecutionResult> modelList) {
        if (modelList == null) {
            return null;
        }
        return modelList.stream()
                .map(this::toEntity)
                .collect(java.util.stream.Collectors.toList());
    }
}