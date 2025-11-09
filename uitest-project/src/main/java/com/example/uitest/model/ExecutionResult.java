package com.example.uitest.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 执行结果模型（增强版）
 * 包含详细的失败步骤信息
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class ExecutionResult {

    /**
     * 执行状态: SUCCESS, PARTIAL_SUCCESS, ERROR, TIMEOUT
     */
    @JsonProperty("status")
    private String status;

  
    /**
     * 失败步骤的详细信息（重点）
     */
    @JsonProperty("failedSteps")
    private List<FailedStepDetail> failedSteps = new ArrayList<>();

    /**
     * 错误信息（全局错误）
     */
    @JsonProperty("error")
    private String error;

    /**
     * 执行日志
     */
    @JsonProperty("logs")
    private List<String> logs = new ArrayList<>();

    /**
     * 时间戳
     */
    @JsonProperty("timestamp")
    private String timestamp;

    /**
     * 开始时间
     */
    private long startTime;

    /**
     * 结束时间
     */
    private long endTime;

    /**
     * 执行时长（毫秒）
     */
    private long duration;

    /**
     * HTML报告路径
     */
    @JsonProperty("htmlReportPath")
    private String htmlReportPath;

    /**
     * 测试用例ID（参数化测试中使用）
     */
    @JsonProperty("testCaseId")
    private String testCaseId;

    /**
     * 数据集ID（参数化测试中使用）
     */
    @JsonProperty("datasetId")
    private String datasetId;

    /**
     * 数据集名称（参数化测试中使用）
     */
    @JsonProperty("datasetName")
    private String datasetName;

    /**
     * 截图目录
     */
    @JsonProperty("screenshotDir")
    private String screenshotDir;

    /**
     * 截图路径
     */
    @JsonProperty("screenshotPath")
    private String screenshotPath;

  
    /**
     * 失败步骤详细信息（新增）
     */
    @Data
    public static class FailedStepDetail {
        /**
         * 失败的步骤在文档中的位置
         */
        @JsonProperty("documentRowIndex")
        private int documentRowIndex;

        /**
         * 步骤序号（执行顺序）
         */
        @JsonProperty("executionIndex")
        private int executionIndex;

        /**
         * 原始步骤描述
         */
        @JsonProperty("originalDescription")
        private String originalDescription;

        /**
         * 解析后的操作类型
         */
        @JsonProperty("action")
        private String action;

        /**
         * 目标元素
         */
        @JsonProperty("target")
        private String target;

        /**
         * 输入值（如果有）
         */
        @JsonProperty("value")
        private String value;

        /**
         * 失败原因
         */
        @JsonProperty("errorMessage")
        private String errorMessage;

        /**
         * 尝试的方法列表
         */
        @JsonProperty("attemptedMethods")
        private List<String> attemptedMethods;

        /**
         * 失败时间戳
         */
        @JsonProperty("timestamp")
        private String timestamp;

        /**
         * 截图路径（如果有）
         */
        @JsonProperty("screenshotPath")
        private String screenshotPath;

        /**
         * 建议的修复方案
         */
        @JsonProperty("suggestedFix")
        private String suggestedFix;
    }
}