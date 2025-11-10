package com.example.uitest.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 步骤批量执行结果实体类
 * 对应数据库表：step_batch_results
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("step_batch_results")
public class StepBatchResultEntity {

    /**
     * 批次ID (主键)
     */
    @TableId(value = "batch_id", type = IdType.ASSIGN_UUID)
    private String batchId;

    /**
     * 测试用例ID
     */
    @TableField("test_case_id")
    private String testCaseId;

    /**
     * 参数化测试用例ID
     */
    @TableField("param_test_case_id")
    private String paramTestCaseId;

    /**
     * 数据集ID
     */
    @TableField("dataset_id")
    private String datasetId;

    /**
     * 数据集名称
     */
    @TableField("dataset_name")
    private String datasetName;

    /**
     * 批次状态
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
     * 总步骤数
     */
    @TableField("total_steps")
    private Integer totalSteps;

    /**
     * 成功数
     */
    @TableField("success_count")
    private Integer successCount;

    /**
     * 失败数
     */
    @TableField("failure_count")
    private Integer failureCount;

    /**
     * 跳过数
     */
    @TableField("skipped_count")
    private Integer skippedCount;

    /**
     * 执行模式
     */
    @TableField("execute_mode")
    private String executeMode;

    /**
     * 错误信息
     */
    @TableField("error_message")
    private String errorMessage;

    /**
     * 截图路径列表
     */
    @TableField("screenshot_paths")
    private String screenshotPaths;

    /**
     * HTML报告路径
     */
    @TableField("html_report_path")
    private String htmlReportPath;

    /**
     * 执行日志
     */
    @TableField("logs")
    private String logs;

    /**
     * 创建时间
     */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}