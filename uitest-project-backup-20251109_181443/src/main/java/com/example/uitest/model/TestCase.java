package com.example.uitest.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * 测试用例模型
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TestCase {

    /**
     * 目标 URL
     */
    @JsonProperty("targetURL")
    private String targetURL;

    /**
     * 测试步骤列表
     */
    @JsonProperty("steps")
    private List<TestInstruction> steps = new ArrayList<>();

    /**
     * 是否在失败时停止（默认 true）
     */
    @JsonProperty("stopOnFailure")
    private boolean stopOnFailure = true;

    /**
     * 测试用例ID
     */
    @JsonProperty("id")
    private String id;

    /**
     * 测试用例名称
     */
    @JsonProperty("name")
    private String name;

    /**
     * 测试用例元数据
     */
    private String caseId;
    private String caseName;
    private String module;
    private String priority;
}

