package com.example.uitest.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 测试用例实体类
 * 对应数据库表：test_cases
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("test_cases")
public class TestCaseEntity {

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
     * 原始文档中的ID
     */
    @TableField("case_id")
    private String caseId;

    /**
     * 原始文档中的名称
     */
    @TableField("case_name")
    private String caseName;

    /**
     * 所属模块
     */
    @TableField("module")
    private String module;

    /**
     * 优先级 (HIGH/MEDIUM/LOW)
     */
    @TableField("priority")
    private String priority;

    /**
     * 目标URL
     */
    @TableField("target_url")
    private String targetUrl;

    /**
     * 失败时是否停止
     */
    @TableField("stop_on_failure")
    private Boolean stopOnFailure;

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