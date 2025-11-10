package com.example.uitest.controller;

import com.example.uitest.model.*;
import com.example.uitest.service.DocxParserService;
import com.example.uitest.service.ParameterizedTestCaseService;
import com.example.uitest.service.TestCaseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * 测试用例管理控制器
 * 专注于测试用例的CRUD操作和数据集管理，不包含执行功能
 */
@RestController
@RequestMapping("/api/v1/testcases")
public class TestCaseController {

    @Autowired
    private DocxParserService docxParserService;

    @Autowired
    private ParameterizedTestCaseService parameterizedTestCaseService;

    @Autowired
    private TestCaseService testCaseService;

    /**
     * 上传Word文档并解析为测试用例
     */
    @PostMapping("/upload")
    public ResponseEntity<Map<String, Object>> uploadDocument(
            @RequestParam("file") MultipartFile file) {

        try {
            // 保存临时文件
            String tempPath = System.getProperty("java.io.tmpdir") + "/" + file.getOriginalFilename();
            file.transferTo(new java.io.File(tempPath));

            // 解析文档
            TestCase testCase = docxParserService.parseTestCaseDocument(tempPath);

            // 创建参数化测试用例
            ParameterizedTestCase paramTest = parameterizedTestCaseService.createParameterizedTest(testCase);

            // 清理临时文件
            new java.io.File(tempPath).delete();

            return ResponseEntity.ok(Map.of(
                "success", true,
                "testCase", testCase,
                "parameterizedTest", paramTest,
                "message", "文档解析成功"
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "error", "文档解析失败: " + e.getMessage()
            ));
        }
    }

    /**
     * 获取所有测试用例（包括参数化测试）
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> getAllTestCases() {
        List<ParameterizedTestCase> paramTests = parameterizedTestCaseService.getAllParameterizedTests();

        return ResponseEntity.ok(Map.of(
            "success", true,
            "testCases", paramTests,
            "count", paramTests.size()
        ));
    }

    /**
     * 获取参数化测试详情
     */
    @GetMapping("/{testId}")
    public ResponseEntity<Map<String, Object>> getTestCase(@PathVariable String testId) {
        ParameterizedTestCase paramTest = parameterizedTestCaseService.getParameterizedTest(testId);

        if (paramTest == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(Map.of(
            "success", true,
            "testCase", paramTest
        ));
    }

    /**
     * 添加测试数据集
     */
    @PostMapping("/{testId}/datasets")
    public ResponseEntity<Map<String, Object>> addDatasets(
            @PathVariable String testId,
            @RequestBody Map<String, Object> request) {

        try {
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> tableData = (List<Map<String, Object>>) request.get("tableData");

            if (tableData == null || tableData.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "表格数据不能为空"
                ));
            }

            List<TestDataset> datasets = parameterizedTestCaseService.addDatasetsFromTable(testId, tableData);

            return ResponseEntity.ok(Map.of(
                "success", true,
                "datasets", datasets,
                "count", datasets.size(),
                "message", "成功添加 " + datasets.size() + " 个数据集"
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "error", "添加数据集失败: " + e.getMessage()
            ));
        }
    }

    /**
     * 更新测试步骤
     */
    @PutMapping("/{testId}/steps/{stepIndex}")
    public ResponseEntity<Map<String, Object>> updateTestStep(
            @PathVariable String testId,
            @PathVariable int stepIndex,
            @RequestBody TestInstruction step) {

        try {
            ParameterizedTestCase paramTest = parameterizedTestCaseService.getParameterizedTest(testId);

            if (paramTest == null) {
                return ResponseEntity.notFound().build();
            }

            List<TestInstruction> templateSteps = paramTest.getTemplateSteps();

            if (stepIndex < 0 || stepIndex >= templateSteps.size()) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "步骤索引无效: " + stepIndex
                ));
            }

            // 更新步骤
            templateSteps.set(stepIndex, step);

            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "步骤更新成功",
                "step", step
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "error", "更新步骤失败: " + e.getMessage()
            ));
        }
    }

  
    /**
     * 删除参数化测试用例
     */
    @DeleteMapping("/{testId}")
    public ResponseEntity<Map<String, Object>> deleteTestCase(@PathVariable String testId) {
        try {
            parameterizedTestCaseService.deleteParameterizedTest(testId);

            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "测试用例删除成功"
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "error", "删除失败: " + e.getMessage()
            ));
        }
    }

    /**
     * 健康检查
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> healthCheck() {
        return ResponseEntity.ok(Map.of(
            "status", "ok",
            "timestamp", System.currentTimeMillis()
        ));
    }
}