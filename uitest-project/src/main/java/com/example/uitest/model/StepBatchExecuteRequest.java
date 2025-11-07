package com.example.uitest.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.util.List;
import java.util.Date;

/**
 * 步骤批量执行请求
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class StepBatchExecuteRequest {
    /**
     * 测试用例ID（可选，如果不提供则直接使用步骤）
     */
    private String testCaseId;

    /**
     * 目标URL
     */
    private String targetURL;

    /**
     * 要执行的步骤列表
     */
    private List<TestInstruction> steps;

    /**
     * 步骤索引列表（用于从现有测试用例中选择步骤）
     */
    private List<Integer> stepIndexes;

    /**
     * 测试数据集ID（用于参数化测试）
     */
    private String datasetId;

    /**
     * 测试参数（直接传入的参数，会覆盖数据集参数）
     */
    private java.util.Map<String, Object> parameters;

    /**
     * 执行模式
     * - SEQUENTIAL: 顺序执行
     * - PARALLEL: 并行执行（实验性功能）
     */
    private String executeMode = "SEQUENTIAL";

    /**
     * 失败时是否继续执行后续步骤
     */
    private boolean continueOnFailure = false;

    /**
     * 步骤间等待时间（毫秒）
     */
    private long stepInterval = 0;

    /**
     * 是否在执行前截图
     */
    private boolean screenshotBeforeStep = false;

    /**
     * 是否在执行后截图
     */
    private boolean screenshotAfterStep = true;

    /**
     * 超时时间（秒）
     */
    private int timeoutSeconds = 300;
}