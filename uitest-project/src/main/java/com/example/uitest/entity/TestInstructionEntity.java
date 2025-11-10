package com.example.uitest.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 测试指令实体类
 * 对应数据库表：test_instructions
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("test_instructions")
public class TestInstructionEntity {

    /**
     * 主键ID (自增)
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 关联测试用例
     */
    @TableField("test_case_id")
    private String testCaseId;

    /**
     * 步骤索引(顺序)
     */
    @TableField("step_index")
    private Integer stepIndex;

    /**
     * 操作类型 (aiTap/aiInput/aiAction/wait)
     */
    @TableField("action")
    private String action;

    /**
     * 目标元素描述
     */
    @TableField("target")
    private String target;

    /**
     * 输入值
     */
    @TableField("value")
    private String value;

    /**
     * XPath定位器
     */
    @TableField("xpath")
    private String xpath;

    /**
     * 原始步骤描述
     */
    @TableField("step_description")
    private String stepDescription;

    /**
     * 创建时间
     */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}