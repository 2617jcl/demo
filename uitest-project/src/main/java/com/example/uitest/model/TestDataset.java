package com.example.uitest.model;

import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

import java.util.Map;
import java.time.LocalDateTime;

/**
 * 测试数据集 - 支持参数化测试
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TestDataset {
    private String id;
    private String name;
    private String description;
    private String testCaseId;  // 关联的测试用例ID
    private Map<String, Object> parameters;  // 参数键值对
    private boolean active;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    public TestDataset(String id, String name, Map<String, Object> parameters) {
        this.id = id;
        this.name = name;
        this.parameters = parameters;
        this.active = true;
        this.createTime = LocalDateTime.now();
        this.updateTime = LocalDateTime.now();
    }
}