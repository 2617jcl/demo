package com.example.uitest.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.example.uitest.service.TestCaseService;
import com.example.uitest.service.ParameterizedTestCaseService;
import com.example.uitest.service.StepBatchExecuteServiceDB;
import java.util.HashMap;
import java.util.Map;

/**
 * 系统状态检查控制器
 */
@RestController
@RequestMapping("/api/v1/system")
public class SystemStatusController {

    @Autowired
    private TestCaseService testCaseService;

    @Autowired
    private ParameterizedTestCaseService parameterizedTestCaseService;

    @Autowired
    private StepBatchExecuteServiceDB stepBatchExecuteServiceDB;

    /**
     * 获取系统状态
     */
    @GetMapping("/status")
    public Map<String, Object> getSystemStatus() {
        Map<String, Object> status = new HashMap<>();

        try {
            // 检查数据库连接
            long testCaseCount = testCaseService.count();
            long paramTestCount = parameterizedTestCaseService.count();
            long batchCount = stepBatchExecuteServiceDB.count();

            status.put("success", true);
            status.put("database", "connected");
            status.put("testCaseCount", testCaseCount);
            status.put("parametricTestCount", paramTestCount);
            status.put("batchResultCount", batchCount);
            status.put("message", "系统运行正常");

        } catch (Exception e) {
            status.put("success", false);
            status.put("error", e.getMessage());
            status.put("message", "系统检查失败");
        }

        return status;
    }
}