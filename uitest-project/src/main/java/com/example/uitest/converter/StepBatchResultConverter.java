package com.example.uitest.converter;

import com.example.uitest.entity.StepBatchResultEntity;
import com.example.uitest.entity.StepExecutionResultEntity;
import com.example.uitest.model.StepBatchResult;
import com.example.uitest.model.StepExecutionResult;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * StepBatchResult实体与模型转换器
 */
@Component
public class StepBatchResultConverter {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final StepExecutionResultConverter stepExecutionResultConverter;

    public StepBatchResultConverter(StepExecutionResultConverter stepExecutionResultConverter) {
        this.stepExecutionResultConverter = stepExecutionResultConverter;
    }

    /**
     * Entity转Model
     */
    public StepBatchResult toModel(StepBatchResultEntity entity) {
        if (entity == null) {
            return null;
        }

        StepBatchResult model = new StepBatchResult();
        model.setBatchId(entity.getBatchId());
        model.setStatus(entity.getStatus());
        model.setStartTime(entity.getStartTime());
        model.setEndTime(entity.getEndTime());
        model.setDuration(entity.getDuration());
        model.setExecuteMode(entity.getExecuteMode());
        model.setDatasetName(entity.getDatasetName());
        model.setErrorMessage(entity.getErrorMessage());
        model.setScreenshotPaths(parseScreenshotPaths(entity.getScreenshotPaths()));
        model.setHtmlReportPath(entity.getHtmlReportPath());
        model.setLogs(parseLogs(entity.getLogs()));

        // 步骤结果将单独从step_execution_results表加载
        model.setStepResults(new ArrayList<>());

        return model;
    }

    /**
     * Model转Entity
     */
    public StepBatchResultEntity toEntity(StepBatchResult model) {
        if (model == null) {
            return null;
        }

        StepBatchResultEntity entity = new StepBatchResultEntity();
        entity.setBatchId(model.getBatchId());
        entity.setStatus(model.getStatus());
        entity.setStartTime(model.getStartTime());
        entity.setEndTime(model.getEndTime());
        entity.setDuration(model.getDuration());
        entity.setExecuteMode(model.getExecuteMode());
        entity.setDatasetName(model.getDatasetName());
        entity.setErrorMessage(model.getErrorMessage());
        entity.setScreenshotPaths(serializeScreenshotPaths(model.getScreenshotPaths()));
        entity.setHtmlReportPath(model.getHtmlReportPath());
        entity.setLogs(serializeLogs(model.getLogs()));

        // 步骤结果将单独保存到step_execution_results表

        return entity;
    }

    /**
     * Entity列表转Model列表
     */
    public List<StepBatchResult> toModelList(List<StepBatchResultEntity> entityList) {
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
    public List<StepBatchResultEntity> toEntityList(List<StepBatchResult> modelList) {
        if (modelList == null) {
            return null;
        }
        return modelList.stream()
                .map(this::toEntity)
                .collect(java.util.stream.Collectors.toList());
    }

    /**
     * 解析截图路径
     */
    private List<String> parseScreenshotPaths(String json) {
        if (json == null || json.isEmpty()) {
            return new ArrayList<>();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (JsonProcessingException e) {
            return new ArrayList<>();
        }
    }

    /**
     * 序列化截图路径
     */
    private String serializeScreenshotPaths(List<String> paths) {
        if (paths == null || paths.isEmpty()) {
            return "[]";
        }
        try {
            return objectMapper.writeValueAsString(paths);
        } catch (JsonProcessingException e) {
            return "[]";
        }
    }

    /**
     * 解析日志
     */
    private List<String> parseLogs(String json) {
        if (json == null || json.isEmpty()) {
            return new ArrayList<>();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (JsonProcessingException e) {
            return new ArrayList<>();
        }
    }

    /**
     * 序列化日志
     */
    private String serializeLogs(List<String> logs) {
        if (logs == null || logs.isEmpty()) {
            return "[]";
        }
        try {
            return objectMapper.writeValueAsString(logs);
        } catch (JsonProcessingException e) {
            return "[]";
        }
    }

    /**
     * 更新统计信息
     */
    private void updateStatistics(StepBatchResult model) {
        if (model.getStepResults() == null || model.getStepResults().isEmpty()) {
            model.setTotalSteps(0);
            model.setSuccessCount(0);
            model.setFailureCount(0);
            model.setSkippedCount(0);
            return;
        }

        int success = 0;
        int failure = 0;
        int skipped = 0;

        for (StepExecutionResult result : model.getStepResults()) {
            if ("SUCCESS".equals(result.getStatus())) {
                success++;
            } else if ("SKIPPED".equals(result.getStatus())) {
                skipped++;
            } else {
                failure++;
            }
        }

        model.setTotalSteps(model.getStepResults().size());
        model.setSuccessCount(success);
        model.setFailureCount(failure);
        model.setSkippedCount(skipped);
    }
}