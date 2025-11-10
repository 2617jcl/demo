package com.example.uitest.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 执行结果实体类
 * 对应数据库表：execution_results
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("execution_results")
public class ExecutionResultEntity {

    /**
     * 主键ID (UUID)
     */
    @TableId(value = "id", type = IdType.ASSIGN_UUID)
    private String id;

    /**
     * 测试用例ID(可选)
     */
    @TableField("test_case_id")
    private String testCaseId;

    /**
     * 参数化测试用例ID(可选)
     */
    @TableField("param_test_case_id")
    private String paramTestCaseId;

    /**
     * 使用的数据集ID
     */
    @TableField("dataset_id")
    private String datasetId;

    /**
     * 数据集名称
     */
    @TableField("dataset_name")
    private String datasetName;

    /**
     * 执行状态
     */
    @TableField("status")
    private String status;

    /**
     * 开始时间戳
     */
    @TableField("start_time")
    private Long startTime;

    /**
     * 结束时间戳
     */
    @TableField("end_time")
    private Long endTime;

    /**
     * 执行时长(毫秒)
     */
    @TableField("duration")
    private Long duration;

    /**
     * 全局错误信息
     */
    @TableField("error_message")
    private String errorMessage;

    /**
     * HTML报告路径
     */
    @TableField("html_report_path")
    private String htmlReportPath;

    /**
     * 截图目录
     */
    @TableField("screenshot_dir")
    private String screenshotDir;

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
     * 创建时间
     */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}