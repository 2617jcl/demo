package com.example.uitest.converter;

import com.example.uitest.entity.TestDatasetsEntity;
import com.example.uitest.model.TestDataset;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * TestDatasets实体与模型转换器
 */
@Component
public class TestDatasetsConverter {

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Entity转Model
     */
    public TestDataset toModel(TestDatasetsEntity entity) {
        if (entity == null) {
            return null;
        }

        TestDataset model = new TestDataset();
        model.setId(entity.getId());
        model.setName(entity.getName());
        model.setDescription(entity.getDescription());
        model.setTestCaseId(entity.getParamTestCaseId());
        model.setActive(entity.getIsActive() != null ? entity.getIsActive() : true);
        model.setCreateTime(entity.getCreateTime());
        model.setUpdateTime(entity.getUpdateTime());

        // 从JSON字符串解析参数
        if (entity.getParameters() != null && !entity.getParameters().isEmpty()) {
            try {
                Map<String, Object> parameters = objectMapper.readValue(entity.getParameters(),
                    new TypeReference<Map<String, Object>>() {});
                model.setParameters(parameters);
            } catch (JsonProcessingException e) {
                // 如果解析失败，返回空的参数Map
                model.setParameters(new HashMap<>());
            }
        } else {
            model.setParameters(new HashMap<>());
        }

        return model;
    }

    /**
     * Model转Entity
     */
    public TestDatasetsEntity toEntity(TestDataset model) {
        if (model == null) {
            return null;
        }

        TestDatasetsEntity entity = new TestDatasetsEntity();
        entity.setId(model.getId());
        entity.setName(model.getName());
        entity.setDescription(model.getDescription());
        entity.setParamTestCaseId(model.getTestCaseId());
        entity.setIsActive(model.isActive());
        entity.setCreateTime(model.getCreateTime());
        entity.setUpdateTime(model.getUpdateTime());

        // 将参数Map转换为JSON字符串
        if (model.getParameters() != null && !model.getParameters().isEmpty()) {
            try {
                String parametersJson = objectMapper.writeValueAsString(model.getParameters());
                entity.setParameters(parametersJson);
            } catch (JsonProcessingException e) {
                // 如果转换失败，保存空字符串
                entity.setParameters("{}");
            }
        } else {
            entity.setParameters("{}");
        }

        return entity;
    }

    /**
     * Entity列表转Model列表
     */
    public List<TestDataset> toModelList(List<TestDatasetsEntity> entityList) {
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
    public List<TestDatasetsEntity> toEntityList(List<TestDataset> modelList) {
        if (modelList == null) {
            return null;
        }
        return modelList.stream()
                .map(this::toEntity)
                .collect(java.util.stream.Collectors.toList());
    }
}