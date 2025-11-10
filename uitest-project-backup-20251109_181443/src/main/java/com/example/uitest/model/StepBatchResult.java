package com.example.uitest.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.util.List;
import java.util.ArrayList;
import java.util.Date;

/**
 * 步骤批量执行结果
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class StepBatchResult {
    /**
     * 批次ID
     */
    private String batchId;

    /**
     * 执行状态
     * - RUNNING: 正在执行
     * - COMPLETED: 全部完成
     * - FAILED: 执行失败
     * - CANCELLED: 已取消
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
     * 总执行时长（毫秒）
     */
    private Long duration;

    /**
     * 每个步骤的执行结果
     */
    private List<StepExecutionResult> stepResults;

    /**
     * 成功执行的步骤数
     */
    private int successCount = 0;

    /**
     * 失败的步骤数
     */
    private int failureCount = 0;

    /**
     * 跳过的步骤数
     */
    private int skippedCount = 0;

    /**
     * 总步骤数
     */
    private int totalSteps = 0;

    /**
     * 执行模式
     */
    private String executeMode;

    /**
     * 使用的测试数据集名称
     */
    private String datasetName;

    /**
     * 错误信息（如果有）
     */
    private String errorMessage;

    /**
     * 截图路径列表
     */
    private List<String> screenshotPaths;

    /**
     * 生成的HTML报告路径
     */
    private String htmlReportPath;

    /**
     * 执行日志
     */
    private List<String> logs;

    /**
     * 获取成功率百分比
     */
    public double getSuccessRate() {
        if (totalSteps == 0) return 0.0;
        return (double) successCount / totalSteps * 100;
    }

    /**
     * 是否全部成功
     */
    public boolean isAllSuccess() {
        return "COMPLETED".equals(status) && failureCount == 0;
    }

    /**
     * 添加步骤执行结果
     */
    public void addStepResult(StepExecutionResult result) {
        stepResults.add(result);

        // 只有当totalSteps为0时才设置（初始化），否则不重复计数
        if (totalSteps == 0) {
            totalSteps = 1;
        }

        if (result.isSuccess()) {
            successCount++;
        } else if (result.isSkipped()) {
            skippedCount++;
        } else {
            failureCount++;
        }
    }

    /**
     * 添加日志
     */
    public void addLog(String log) {
        if (this.logs == null) {
            this.logs = new ArrayList<>();
        }
        this.logs.add(log);
    }
}