package com.example.uitest.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 统一的步骤执行结果实体类
 * 对应数据库表：step_execution_results
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("step_execution_results")
public class StepExecutionResultEntity {

    /**
     * 主键ID (自增)
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 完整测试执行ID
     */
    @TableField("execution_id")
    private String executionId;

    /**
     * 批量执行ID
     */
    @TableField("batch_id")
    private String batchId;

    /**
     * 测试用例ID
     */
    @TableField("test_case_id")
    private String testCaseId;

    /**
     * 步骤索引
     */
    @TableField("step_index")
    private Integer stepIndex;

    /**
     * 步骤描述
     */
    @TableField("step_description")
    private String stepDescription;

    /**
     * 文档中的行号（原始位置）
     */
    @TableField("document_row_index")
    private Integer documentRowIndex;

    /**
     * 执行状态 (SUCCESS/FAILED/SKIPPED/TIMEOUT)
     */
    @TableField("status")
    private String status;

    /**
     * 开始时间
     */
    @TableField("start_time")
    private Long startTime;

    /**
     * 结束时间
     */
    @TableField("end_time")
    private Long endTime;

    /**
     * 执行时长
     */
    @TableField("duration")
    private Long duration;

    /**
     * 操作类型
     */
    @TableField("action")
    private String action;

    /**
     * 目标元素
     */
    @TableField("target")
    private String target;

    /**
     * 输入值
     */
    @TableField("value")
    private String value;

    /**
     * 错误信息
     */
    @TableField("error_message")
    private String errorMessage;

    /**
     * 错误详情
     */
    @TableField("error_details")
    private String errorDetails;

    /**
     * 尝试的方法 (JSON数组)
     */
    @TableField("attempted_methods")
    private String attemptedMethods;

    /**
     * 修复建议
     */
    @TableField("repair_suggestion")
    private String repairSuggestion;

    /**
     * 截图路径
     */
    @TableField("screenshot_path")
    private String screenshotPath;

    /**
     * 执行方法 (xpath/playwright/ai)
     */
    @TableField("execution_method")
    private String executionMethod;

    /**
     * 创建时间
     */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}