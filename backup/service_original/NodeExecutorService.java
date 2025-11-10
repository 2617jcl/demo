package com.example.uitest.service;

import com.example.uitest.model.TestCase;
import com.example.uitest.model.ExecutionResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Node.js 执行器服务 - 调用 Node.js 脚本执行测试（增强版）
 */
@Service
public class NodeExecutorService {

    private static final Logger logger = LoggerFactory.getLogger(NodeExecutorService.class);
    private final ObjectMapper objectMapper = new ObjectMapper();

    // Node.js 脚本路径（需要配置）
    private static final String NODE_SCRIPT_PATH = "scripts/run_executor_enhanced.js";

    /**
     * 执行测试用例
     *
     * @param testCase 测试用例配置
     * @param logCallback 实时日志回调（可选）
     * @return 执行结果
     */
    public ExecutionResult executeTestCase(TestCase testCase, Consumer<String> logCallback) {
        logger.info("开始执行测试用例，URL: {}, 步骤数: {}",
                testCase.getTargetURL(), testCase.getSteps().size());

        ExecutionResult result = new ExecutionResult();
        result.setStartTime(System.currentTimeMillis());

        try {
            // 1. 将测试用例转换为 JSON
            String configJson = objectMapper.writeValueAsString(testCase);
            logger.debug("生成配置 JSON: {}", configJson);

            // 2. 构建 Node.js 进程
            ProcessBuilder processBuilder = new ProcessBuilder(
                    "node",
                    NODE_SCRIPT_PATH
            );

            // 设置工作目录
            processBuilder.directory(new File(System.getProperty("user.dir")));

            // 合并错误流到标准输出
            processBuilder.redirectErrorStream(true);

            // 3. 启动进程
            Process process = processBuilder.start();

            // 4. 通过 stdin 发送配置
            try (OutputStream stdin = process.getOutputStream();
                 OutputStreamWriter writer = new OutputStreamWriter(stdin, StandardCharsets.UTF_8)) {
                writer.write(configJson);
                writer.flush();
            }

            // 5. 实时读取输出
            List<String> outputLines = new ArrayList<>();
            StringBuilder jsonResult = new StringBuilder();
            boolean inJsonBlock = false;

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {

                String line;
                while ((line = reader.readLine()) != null) {
                    // 检测 JSON 结果块
                    if (line.contains("--- RESULT_JSON_START ---")) {
                        inJsonBlock = true;
                        continue;
                    }
                    if (line.contains("--- RESULT_JSON_END ---")) {
                        inJsonBlock = false;
                        continue;
                    }

                    // 收集 JSON 结果
                    if (inJsonBlock) {
                        jsonResult.append(line).append("\n");
                    } else {
                        // 普通日志输出
                        outputLines.add(line);
                        logger.info("[Node.js] {}", line);

                        // 调用回调函数（如果有）
                        if (logCallback != null) {
                            logCallback.accept(line);
                        }
                    }
                }
            }

            // 6. 等待进程结束
            boolean finished = process.waitFor(5, TimeUnit.MINUTES);

            if (!finished) {
                logger.error("Node.js 进程执行超时，强制终止");
                process.destroyForcibly();
                result.setStatus("TIMEOUT");
                result.setError("执行超时（5分钟）");
                return result;
            }

            int exitCode = process.exitValue();
            logger.info("Node.js 进程退出，退出码: {}", exitCode);

            // 7. 解析执行结果
            if (jsonResult.length() > 0) {
                try {
                    ExecutionResult nodeResult = objectMapper.readValue(
                            jsonResult.toString(), ExecutionResult.class);

                    result.setStatus(nodeResult.getStatus());
                    result.setFailedSteps(nodeResult.getFailedSteps());
                    result.setError(nodeResult.getError());

                    // 记录失败步骤
                    if (nodeResult.getFailedSteps() != null && !nodeResult.getFailedSteps().isEmpty()) {
                        logger.warn("检测到 {} 个失败步骤:", nodeResult.getFailedSteps().size());
                        for (ExecutionResult.FailedStepDetail detail : nodeResult.getFailedSteps()) {
                            logger.warn("  - 文档第 {} 行: {} ({})",
                                    detail.getDocumentRowIndex() + 1,
                                    detail.getOriginalDescription(),
                                    detail.getErrorMessage());
                        }
                    }

                } catch (Exception e) {
                    logger.error("解析 Node.js 返回的 JSON 结果失败", e);
                    result.setStatus("ERROR");
                    result.setError("解析结果失败: " + e.getMessage());
                }
            } else {
                logger.warn("未收到 JSON 格式的执行结果");
                result.setStatus(exitCode == 0 ? "SUCCESS" : "ERROR");
            }

            // 8. 保存日志
            result.setLogs(outputLines);

        } catch (IOException e) {
            logger.error("启动 Node.js 进程失败", e);
            result.setStatus("ERROR");
            result.setError("启动进程失败: " + e.getMessage());

        } catch (InterruptedException e) {
            logger.error("等待进程结束时被中断", e);
            Thread.currentThread().interrupt();
            result.setStatus("INTERRUPTED");
            result.setError("执行被中断");

        } finally {
            result.setEndTime(System.currentTimeMillis());
            result.setDuration(result.getEndTime() - result.getStartTime());
        }

        return result;
    }

    /**
     * 验证 Node.js 环境
     */
    public boolean validateNodeEnvironment() {
        try {
            ProcessBuilder pb = new ProcessBuilder("node", "--version");
            Process process = pb.start();
            process.waitFor(5, TimeUnit.SECONDS);

            int exitCode = process.exitValue();
            if (exitCode == 0) {
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(process.getInputStream()))) {
                    String version = reader.readLine();
                    logger.info("检测到 Node.js 版本: {}", version);
                    return true;
                }
            }
        } catch (Exception e) {
            logger.error("Node.js 环境验证失败", e);
        }

        return false;
    }

    /**
     * 异步执行测试用例
     */
    public void executeTestCaseAsync(TestCase testCase,
                                     Consumer<String> logCallback,
                                     Consumer<ExecutionResult> resultCallback) {
        new Thread(() -> {
            try {
                ExecutionResult result = executeTestCase(testCase, logCallback);
                if (resultCallback != null) {
                    resultCallback.accept(result);
                }
            } catch (Exception e) {
                logger.error("异步执行测试用例时发生错误", e);

                ExecutionResult errorResult = new ExecutionResult();
                errorResult.setStatus("ERROR");
                errorResult.setError("异步执行失败: " + e.getMessage());

                if (resultCallback != null) {
                    resultCallback.accept(errorResult);
                }
            }
        }).start();
    }
}