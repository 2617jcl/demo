package com.example.uitest.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 测试数据集实体类
 * 对应数据库表：test_datasets
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("test_datasets")
public class TestDatasetsEntity {

    /**
     * 主键ID (UUID)
     */
    @TableId(value = "id", type = IdType.ASSIGN_UUID)
    private String id;

    /**
     * 关联参数化测试用例
     */
    @TableField("param_test_case_id")
    private String paramTestCaseId;

    /**
     * 数据集名称
     */
    @TableField("name")
    private String name;

    /**
     * 描述
     */
    @TableField("description")
    private String description;

    /**
     * 参数键值对(JSON格式)
     */
    @TableField("parameters")
    private String parameters;

    /**
     * 是否激活
     */
    @TableField("is_active")
    private Boolean isActive;

    /**
     * 创建时间
     */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}