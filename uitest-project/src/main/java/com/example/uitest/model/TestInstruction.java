package com.example.uitest.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * 测试指令模型（增强版）
 * 支持失败标注和步骤追踪
 */
@Data
public class TestInstruction {

    /**
     * 操作类型: aiTap, aiInput, aiAction, wait
     */
    @JsonProperty("action")
    private String action;

    /**
     * 目标元素描述
     */
    @JsonProperty("target")
    private String target;

    /**
     * 输入值（仅用于 aiInput）
     */
    @JsonProperty("value")
    private String value;

    /**
     * XPath 定位器（可选，优先使用）
     */
    @JsonProperty("xpath")
    private String xpath;

    /**
     * 原始步骤描述（用于失败报告）
     */
    @JsonProperty("stepDescription")
    private String stepDescription;

    /**
     * 步骤在文档中的索引（行号）
     */
    @JsonProperty("stepIndex")
    private int stepIndex;

    /**
     * 子步骤索引（如果是复合步骤拆分的）
     */
    @JsonProperty("subStepIndex")
    private int subStepIndex;

    /**
     * 执行结果状态（执行后填充）
     */
    private String status;

    /**
     * 失败原因（如果失败）
     */
    private String errorMessage;

    /**
     * 执行时间戳
     */
    private long timestamp;

    /**
     * 使用的执行方法（xpath/playwright/ai）
     */
    private String executionMethod;
}