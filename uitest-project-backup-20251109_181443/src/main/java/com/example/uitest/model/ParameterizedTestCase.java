package com.example.uitest.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.util.List;
import java.util.Map;
import java.time.LocalDateTime;

/**
 * 参数化测试用例
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ParameterizedTestCase {
    private String id;
    private String name;
    private String targetURL;
    private String description;
    private List<TestInstruction> templateSteps;  // 模板步骤（包含占位符）
    private List<TestDataset> datasets;          // 测试数据集
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    /**
     * 使用指定数据生成实际的测试步骤
     */
    public TestCase generateTestCase(TestDataset dataset) {
        TestCase testCase = new TestCase();
        testCase.setTargetURL(this.targetURL);
        testCase.setId(this.id + "_" + dataset.getId());
        testCase.setName(this.name + " - " + dataset.getName());

        // 替换步骤中的占位符
        for (TestInstruction templateStep : templateSteps) {
            TestInstruction actualStep = new TestInstruction();
            actualStep.setAction(templateStep.getAction());
            actualStep.setStepIndex(templateStep.getStepIndex());

            // 替换目标中的占位符
            String target = replacePlaceholders(templateStep.getTarget(), dataset.getParameters());
            actualStep.setTarget(target);

            // 替换值中的占位符
            if (templateStep.getValue() != null) {
                String value = replacePlaceholders(templateStep.getValue(), dataset.getParameters());
                actualStep.setValue(value);
            }

            actualStep.setStepDescription(templateStep.getStepDescription());
            testCase.getSteps().add(actualStep);
        }

        return testCase;
    }

    /**
     * 替换字符串中的占位符
     * 支持格式：${参数名}
     */
    private String replacePlaceholders(String template, Map<String, Object> parameters) {
        if (template == null || parameters == null) {
            return template;
        }

        String result = template;
        System.out.println("替换占位符 - 原始文本: " + template);
        System.out.println("替换占位符 - 参数Map: " + parameters);
        System.out.println("替换占位符 - 参数数量: " + parameters.size());

        for (Map.Entry<String, Object> entry : parameters.entrySet()) {
            String placeholder = "${" + entry.getKey() + "}";
            System.out.println("检查占位符: " + placeholder + " -> " + entry.getValue());
            if (result.contains(placeholder)) {
                result = result.replace(placeholder, String.valueOf(entry.getValue()));
                System.out.println("替换成功! 结果: " + result);
            }
        }

        return result;
    }
}