package com.example.uitest.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 执行日志实体类
 * 对应数据库表：execution_logs
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("execution_logs")
public class ExecutionLogEntity {

    /**
     * 主键ID (自增)
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 执行ID
     */
    @TableField("execution_id")
    private String executionId;

    /**
     * 批次ID
     */
    @TableField("batch_id")
    private String batchId;

    /**
     * 步骤结果ID (可选)
     */
    @TableField("step_result_id")
    private Long stepResultId;

    /**
     * 日志级别 (INFO/WARN/ERROR)
     */
    @TableField("log_level")
    private String logLevel;

    /**
     * 日志内容
     */
    @TableField("message")
    private String message;

    /**
     * 创建时间
     */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}