package com.example.uitest.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 参数化测试用例实体类
 * 对应数据库表：parameterized_test_cases
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("parameterized_test_cases")
public class ParameterizedTestCaseEntity {

    /**
     * 主键ID (UUID)
     */
    @TableId(value = "id", type = IdType.ASSIGN_UUID)
    private String id;

    /**
     * 测试用例名称
     */
    @TableField("name")
    private String name;

    /**
     * 目标URL
     */
    @TableField("target_url")
    private String targetUrl;

    /**
     * 描述
     */
    @TableField("description")
    private String description;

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