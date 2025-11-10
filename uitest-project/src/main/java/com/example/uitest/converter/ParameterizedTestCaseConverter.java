package com.example.uitest.converter;

import com.example.uitest.entity.ParameterizedTestCaseEntity;
import com.example.uitest.entity.TestDatasetsEntity;
import com.example.uitest.model.ParameterizedTestCase;
import com.example.uitest.model.TestDataset;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * ParameterizedTestCase实体与模型转换器
 */
@Component
public class ParameterizedTestCaseConverter {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final TestDatasetsConverter datasetsConverter;

    public ParameterizedTestCaseConverter(TestDatasetsConverter datasetsConverter) {
        this.datasetsConverter = datasetsConverter;
    }

    /**
     * Entity转Model
     */
    public ParameterizedTestCase toModel(ParameterizedTestCaseEntity entity) {
        if (entity == null) {
            return null;
        }

        ParameterizedTestCase model = new ParameterizedTestCase();
        model.setId(entity.getId());
        model.setName(entity.getName());
        model.setTargetURL(entity.getTargetUrl());
        model.setDescription(entity.getDescription());
        model.setCreateTime(entity.getCreateTime());
        model.setUpdateTime(entity.getUpdateTime());

        // 从instruction_ids解析步骤（实际实现中可能需要关联查询）
        model.setTemplateSteps(new ArrayList<>());

        return model;
    }

    /**
     * Model转Entity
     */
    public ParameterizedTestCaseEntity toEntity(ParameterizedTestCase model) {
        if (model == null) {
            return null;
        }

        ParameterizedTestCaseEntity entity = new ParameterizedTestCaseEntity();
        entity.setId(model.getId());
        entity.setName(model.getName());
        entity.setTargetUrl(model.getTargetURL());
        entity.setDescription(model.getDescription());
        entity.setCreateTime(model.getCreateTime());
        entity.setUpdateTime(model.getUpdateTime());

        // 在实际实现中，需要将模板步骤保存为JSON或关联到test_instructions表
        // 这里简化处理，暂时留空

        return entity;
    }

    /**
     * Entity列表转Model列表
     */
    public List<ParameterizedTestCase> toModelList(List<ParameterizedTestCaseEntity> entityList) {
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
    public List<ParameterizedTestCaseEntity> toEntityList(List<ParameterizedTestCase> modelList) {
        if (modelList == null) {
            return null;
        }
        return modelList.stream()
                .map(this::toEntity)
                .collect(java.util.stream.Collectors.toList());
    }
}