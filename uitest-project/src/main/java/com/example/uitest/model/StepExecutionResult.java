package com.example.uitest.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.util.Date;
import java.util.Map;

/**
 * 单个步骤的执行结果
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class StepExecutionResult {
    /**
     * 步骤索引
     */
    private int stepIndex;

    /**
     * 步骤描述
     */
    private String stepDescription;

    /**
     * 执行状态
     * - SUCCESS: 成功
     * - FAILED: 失败
     * - SKIPPED: 跳过
     * - TIMEOUT: 超时
     */
    private String status;

    /**
     * 开始时间
     */
    private Long startTime;

    /**
     * 结束时间
     */
    private Long endTime;

    /**
     * 执行时长（毫秒）
     */
    private Long duration;

    /**
     * 执行的动作
     */
    private String action;

    /**
     * 目标元素
     */
    private String target;

    /**
     * 输入值
     */
    private String value;

    /**
     * 错误信息
     */
    private String errorMessage;

    /**
     * 错误详情（技术细节）
     */
    private String errorDetails;

    /**
     * 修复建议
     */
    private String repairSuggestion;

    /**
     * 截图路径（失败时的截图）
     */
    private String screenshotPath;

    /**
     * 批次ID（关联到StepBatchResult）
     */
    private String batchId;

    /**
     * 是否成功
     */
    public boolean isSuccess() {
        return "SUCCESS".equals(status);
    }

    /**
     * 是否失败
     */
    public boolean isFailed() {
        return "FAILED".equals(status);
    }

    /**
     * 是否跳过
     */
    public boolean isSkipped() {
        return "SKIPPED".equals(status);
    }

    /**
     * 是否超时
     */
    public boolean isTimeout() {
        return "TIMEOUT".equals(status);
    }
}