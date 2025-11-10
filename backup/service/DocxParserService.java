package com.example.uitest.service;

import com.example.uitest.model.TestCase;
import com.example.uitest.model.TestInstruction;
import org.apache.poi.xwpf.usermodel.*;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 文档解析服务 - 将 Word 文档解析为测试指令
 * 增强版：支持复合步骤拆分和更强的URL识别
 */
@Service
public class DocxParserService {

    private static final Logger logger = LoggerFactory.getLogger(DocxParserService.class);

    /**
     * 解析 Word 文档,提取测试用例
     *
     */
    public TestCase parseTestCaseDocument(String filePath) throws IOException {
        logger.info("开始解析文档: {}", filePath);

        TestCase testCase = new TestCase();
        List<TestInstruction> instructions = new ArrayList<>();
        String targetURL = null;


        try (FileInputStream fis = new FileInputStream(filePath);
             XWPFDocument document = new XWPFDocument(fis)) {

            // 先尝试从所有段落中提取 URL（优先级最高）
            targetURL = extractURLFromParagraphs(document.getParagraphs());
            if (targetURL != null) {
                logger.info("从段落中提取到 URL: {}", targetURL);
            }

            // 遍历所有表格
            List<XWPFTable> tables = document.getTables();
            logger.info("找到 {} 个表格", tables.size());

            for (XWPFTable table : tables) {
                // 解析表头
                XWPFTableRow headerRow = table.getRow(0);
                List<String> headers = new ArrayList<>();
                for (XWPFTableCell cell : headerRow.getTableCells()) {
                    headers.add(cell.getText().trim());
                }

                // 查找必需的列索引
                int stepColIndex = findColumnIndex(headers, "测试步骤", "步骤", "操作步骤");
                int expectedColIndex = findColumnIndex(headers, "预期结果", "期望结果", "预期");
                int urlColIndex = findColumnIndex(headers, "目标网址", "URL", "网址", "地址");

                if (stepColIndex == -1) {
                    logger.warn("表格缺少'测试步骤'列,跳过");
                    continue;
                }

                logger.info("找到表头: {}", headers);

                // 解析数据行
                for (int i = 1; i < table.getRows().size(); i++) {
                    XWPFTableRow row = table.getRow(i);

                    // 提取测试步骤描述
                    String stepDescription = getCellText(row, stepColIndex);
                    if (stepDescription.isEmpty()) {
                        continue;
                    }

                    // 提取预期结果
                    String expectedResult = expectedColIndex != -1 ?
                            getCellText(row, expectedColIndex) : null;

                    // 从 URL 列提取（如果还没有 URL）
                    if (targetURL == null && urlColIndex != -1) {
                        String urlFromCell = getCellText(row, urlColIndex);
                        if (isValidURL(urlFromCell)) {
                            targetURL = urlFromCell;
                            logger.info("从'目标网址'列提取 URL: {}", targetURL);
                        }
                    }

                    // 从步骤描述中提取 URL（备用）
                    if (targetURL == null) {
                        String extractedURL = extractURLFromDescription(stepDescription);
                        if (extractedURL != null) {
                            targetURL = extractedURL;
                            logger.info("从步骤描述中提取 URL: {}", targetURL);
                        }
                    }

                    logger.info("处理第 {} 行: {}", i + 1, stepDescription);

                    // 将步骤转换为指令（支持复合步骤拆分）
                    List<TestInstruction> stepInstructions =
                            convertStepToInstructions(stepDescription, expectedResult, i);
                    instructions.addAll(stepInstructions);
                }
            }

            // 如果仍未找到 URL，记录警告
            if (targetURL == null) {
                logger.warn("未能从文档中提取到目标 URL，请确保文档中包含有效的 URL");
            }

            testCase.setTargetURL(targetURL);
            testCase.setSteps(instructions);

            logger.info("解析完成,共生成 {} 条指令, URL: {}", instructions.size(), targetURL);

        } catch (IOException e) {
            logger.error("解析文档时发生错误", e);
            throw e;
        }

        return testCase;
    }

    /**
     * 从段落中提取 URL
     */
    private String extractURLFromParagraphs(List<XWPFParagraph> paragraphs) {
        for (XWPFParagraph paragraph : paragraphs) {
            String text = paragraph.getText();
            String url = extractURLFromDescription(text);
            if (url != null) {
                return url;
            }
        }
        return null;
    }

    /**
     * 将测试步骤转换为 Midscene 指令（支持复合步骤拆分）
     */
    private List<TestInstruction> convertStepToInstructions(
            String stepDescription, String expectedResult, int rowIndex) {

        List<TestInstruction> instructions = new ArrayList<>();
        String lowerDesc = stepDescription.toLowerCase();

        // 首先检测是否是复合步骤（包含多个操作）
        logger.info("开始处理步骤: {}", stepDescription);
        List<String> subSteps = splitCompositeStep(stepDescription);

        logger.info("拆分结果: {} (数量: {})", subSteps, subSteps.size());

        if (subSteps.size() > 1) {
            logger.info("检测到复合步骤，拆分为 {} 个子步骤", subSteps.size());
            for (int i = 0; i < subSteps.size(); i++) {
                String subStep = subSteps.get(i);
                logger.info("处理子步骤 {}: {}", i + 1, subStep);
                TestInstruction instruction = parseSingleStep(subStep, null, rowIndex, i);
                if (instruction != null) {
                    instructions.add(instruction);
                }
            }
        } else {
            // 单一步骤
            logger.info("作为单一步骤处理: {}", stepDescription);
            TestInstruction instruction = parseSingleStep(stepDescription, expectedResult, rowIndex, 0);
            if (instruction != null) {
                instructions.add(instruction);
            }
        }

        // 自动注入验证步骤
        if (expectedResult != null && !expectedResult.isEmpty()) {
            TestInstruction verification = new TestInstruction();
            verification.setAction("aiAction");
            verification.setTarget("验证 " + expectedResult);
            verification.setStepIndex(rowIndex);
            verification.setStepDescription(stepDescription);
            instructions.add(verification);
            logger.info("自动注入验证: {}", expectedResult);
        }

        return instructions;
    }

    /**
     * 拆分复合步骤（混合策略）
     * 按优先级尝试多种拆分方法
     */
    private List<String> splitCompositeStep(String stepDescription) {
        // 1. 优先级1：基于引号的通用拆分
        List<String> quotedResult = splitByQuotes(stepDescription);
        if (quotedResult.size() > 1) {
            logger.info("使用引号拆分成功: {} -> {}", stepDescription, quotedResult);
            return quotedResult;
        }

        // 2. 优先级2：扩展正则表达式匹配
        List<String> regexResult = splitByRegexPatterns(stepDescription);
        if (regexResult.size() > 1) {
            logger.info("使用正则拆分成功: {} -> {}", stepDescription, regexResult);
            return regexResult;
        }

        // 3. 优先级3：语义字段识别
        List<String> semanticResult = splitBySemantic(stepDescription);
        if (semanticResult.size() > 1) {
            logger.info("使用语义拆分成功: {} -> {}", stepDescription, semanticResult);
            return semanticResult;
        }

        // 4. 兜底方案：返回原始步骤
        return Arrays.asList(stepDescription);
    }

    /**
     * 基于引号的通用拆分（第一优先级）
     * 智能识别所有引号对和对应的字段名
     */
    private List<String> splitByQuotes(String stepDescription) {
        List<String> subSteps = new ArrayList<>();
        logger.info("开始引号拆分: {}", stepDescription);

        // 提取所有引号中的值
        List<String> quotedValues = new ArrayList<>();
        List<Integer> quotePositions = new ArrayList<>();

        Pattern quotePattern = Pattern.compile("[\"'「『\\[\\\\]]([^\"'」』\\\\\\]]+)[\"'」』\\\\]]");
        Matcher quoteMatcher = quotePattern.matcher(stepDescription);
        while (quoteMatcher.find()) {
            quotedValues.add(quoteMatcher.group(1).trim());
            quotePositions.add(quoteMatcher.start());
        }

        logger.info("找到引号值: {}, 位置: {}", quotedValues, quotePositions);

        // 如果有多个引号值，尝试智能拆分
        if (quotedValues.size() > 1) {
            List<String> fieldNames = extractFieldNames(stepDescription, quotePositions);
            logger.info("提取的字段名: {}", fieldNames);

            // 确保字段名数量和值数量匹配
            while (fieldNames.size() < quotedValues.size()) {
                fieldNames.add("输入框"); // 默认字段名
            }

            // 生成拆分后的步骤
            for (int i = 0; i < quotedValues.size(); i++) {
                String fieldName = fieldNames.get(i);
                String value = quotedValues.get(i);
                if (!fieldName.isEmpty()) {
                    String step = String.format("输入%s为「%s」", fieldName, value);
                    subSteps.add(step);
                    logger.info("生成拆分步骤 {}: {}", i + 1, step);
                }
            }
        } else {
            logger.info("引号数量不足，跳过引号拆分");
        }

        return subSteps;
    }

    /**
     * 智能提取字段名
     * 根据引号位置前的文字推断字段名
     */
    private List<String> extractFieldNames(String description, List<Integer> quotePositions) {
        List<String> fieldNames = new ArrayList<>();

        for (int i = 0; i < quotePositions.size(); i++) {
            int startPos = (i == 0) ? 0 : quotePositions.get(i - 1);
            int endPos = quotePositions.get(i);

            String beforeQuote = description.substring(startPos, endPos);
            logger.debug("引号 {} 前的文本: '{}'", i + 1, beforeQuote);
            String fieldName = extractFieldNameFromContext(beforeQuote);
            fieldNames.add(fieldName);
        }

        return fieldNames;
    }

    /**
     * 从上下文中提取字段名
     */
    private String extractFieldNameFromContext(String context) {
        logger.debug("提取字段名，上下文: '{}'", context);

        // 常见字段关键词
        String[] fieldKeywords = {
            "用户名", "密码", "账号", "邮箱", "手机号", "验证码", "姓名", "地址", "电话",
            "username", "password", "email", "phone", "name", "address"
        };

        for (String keyword : fieldKeywords) {
            if (context.toLowerCase().contains(keyword.toLowerCase())) {
                // 尝试提取完整的字段名
                Pattern pattern = Pattern.compile("([^，,和与及\\s]*" + Pattern.quote(keyword) + "[^，,和与及\\s]*)", Pattern.CASE_INSENSITIVE);
                Matcher matcher = pattern.matcher(context);
                if (matcher.find()) {
                    String result = matcher.group(1).trim();
                    logger.debug("通过关键词 '{}' 找到字段名: '{}'", keyword, result);
                    return result;
                }
            }
        }

        // 如果没有找到关键字，尝试提取引号前的最后一个词
        String[] words = context.replaceAll("[，,和与及:：]", " ").split("\\s+");
        for (int i = words.length - 1; i >= 0; i--) {
            String word = words[i].trim();
            if (!word.isEmpty() && !word.matches("(?:输入|填写|enter|input)")) {
                logger.debug("通过词分割找到字段名: '{}'", word);
                return word;
            }
        }

        logger.debug("使用默认字段名: 输入框");
        return "输入框"; // 默认字段名
    }

    /**
     * 扩展正则表达式匹配（第二优先级）
     * 覆盖更多语法变体
     */
    private List<String> splitByRegexPatterns(String stepDescription) {
        List<String> subSteps = new ArrayList<>();

        // 模式1: 引号+逗号分隔 - 输入"admin"到用户名，输入"123"到密码
        Pattern pattern1 = Pattern.compile(
                "输入[\"']([^\"']+)[\"'][^，,]*?([^，,和与及]+)[，,]\\s*输入[\"']([^\"']+)[\"'][^，,]*?([^，,和与及]+)",
                Pattern.CASE_INSENSITIVE
        );
        Matcher matcher1 = pattern1.matcher(stepDescription);
        if (matcher1.find()) {
            subSteps.add(String.format("输入%s为「%s」", matcher1.group(2).trim(), matcher1.group(1).trim()));
            subSteps.add(String.format("输入%s为「%s」", matcher1.group(4).trim(), matcher1.group(3).trim()));
            return subSteps;
        }

        // 模式2: 冒号分隔 - 用户名："admin"，密码："123"
        Pattern pattern2 = Pattern.compile(
                "([^：:]+)[：:]\\s*[\"']([^\"']+)[\"'][，,]\\s*([^：:]+)[：:]\\s*[\"']([^\"']+)[\"']"
        );
        Matcher matcher2 = pattern2.matcher(stepDescription);
        if (matcher2.find()) {
            subSteps.add(String.format("输入%s为「%s」", matcher2.group(1).trim(), matcher2.group(2).trim()));
            subSteps.add(String.format("输入%s为「%s」", matcher2.group(3).trim(), matcher2.group(4).trim()));
            return subSteps;
        }

        // 模式3: 英文字段名 - enter username "admin" and password "123"
        Pattern pattern3 = Pattern.compile(
                "(?:enter|input)\\s+(username|password|email|phone)\\s+[\"']([^\"']+)[\"']\\s+(?:and|,)\\s+(username|password|email|phone)\\s+[\"']([^\"']+)[\"']",
                Pattern.CASE_INSENSITIVE
        );
        Matcher matcher3 = pattern3.matcher(stepDescription);
        if (matcher3.find()) {
            String field1 = translateFieldName(matcher3.group(1));
            String field2 = translateFieldName(matcher3.group(3));
            subSteps.add(String.format("输入%s为「%s」", field1, matcher3.group(2).trim()));
            subSteps.add(String.format("输入%s为「%s」", field2, matcher3.group(4).trim()));
            return subSteps;
        }

        // 模式4: 无引号但有明确分隔符 - 输入用户名admin和密码123456
        Pattern pattern4 = Pattern.compile(
                "输入\\s*([^和\\d\"]+)\\s*([a-zA-Z0-9_@.]+)\\s*和\\s*([^和\\d\"]+)\\s*([a-zA-Z0-9_@.]+)"
        );
        Matcher matcher4 = pattern4.matcher(stepDescription);
        if (matcher4.find()) {
            // 确保没有引号存在
            if (!stepDescription.contains("\"") && !stepDescription.contains("'") &&
                !stepDescription.contains("「") && !stepDescription.contains("」")) {
                subSteps.add(String.format("输入%s为「%s」", matcher4.group(1).trim(), matcher4.group(2).trim()));
                subSteps.add(String.format("输入%s为「%s」", matcher4.group(3).trim(), matcher4.group(4).trim()));
                return subSteps;
            }
        }

        return subSteps;
    }

    /**
     * 翻译英文字段名为中文
     */
    private String translateFieldName(String englishField) {
        switch (englishField.toLowerCase()) {
            case "username": return "用户名";
            case "password": return "密码";
            case "email": return "邮箱";
            case "phone": return "手机号";
            default: return englishField;
        }
    }

    /**
     * 语义字段识别（第三优先级）
     * 基于常见输入字段的语义拆分
     */
    private List<String> splitBySemantic(String stepDescription) {
        List<String> subSteps = new ArrayList<>();

        // 常见字段识别
        String[] commonFields = {
            "用户名", "密码", "账号", "邮箱", "手机号", "验证码", "姓名", "地址"
        };

        // 分隔符识别
        String[] separators = {"和", "及", "然后", "接着", "再", "，", "、", ",", ";"};

        // 尝试按分隔符拆分
        for (String separator : separators) {
            if (stepDescription.contains(separator)) {
                String[] parts = stepDescription.split(Pattern.quote(separator));
                if (parts.length >= 2) {
                    for (String part : parts) {
                        part = part.trim();
                        if (!part.isEmpty() && containsInputKeywords(part)) {
                            subSteps.add(part);
                        }
                    }
                    if (subSteps.size() > 1) {
                        return subSteps;
                    }
                }
            }
        }

        return subSteps;
    }

    /**
     * 检查是否包含输入关键词
     */
    private boolean containsInputKeywords(String text) {
        String[] inputKeywords = {"输入", "填写", "enter", "input", "键入"};
        for (String keyword : inputKeywords) {
            if (text.toLowerCase().contains(keyword.toLowerCase())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 解析单个步骤
     */
    private TestInstruction parseSingleStep(String stepDescription, String expectedResult,
                                            int rowIndex, int subIndex) {
        String lowerDesc = stepDescription.toLowerCase();
        TestInstruction instruction = null;

        // 规则 1: 点击操作
        if (lowerDesc.contains("点击") || lowerDesc.contains("click")) {
            instruction = parseClickInstruction(stepDescription);
        }
        // 规则 2: 输入操作
        else if (lowerDesc.contains("输入") || lowerDesc.contains("填写") ||
                lowerDesc.contains("input") || lowerDesc.contains("type")) {
            instruction = parseInputInstruction(stepDescription);

            // 如果parseInputInstruction返回null，说明是多输入步骤，需要特殊处理
            if (instruction == null) {
                // 对于多输入步骤，使用aiAction让AI自己处理
                instruction = new TestInstruction();
                instruction.setAction("aiAction");
                instruction.setTarget(stepDescription);
                logger.info("多输入步骤使用aiAction处理: {}", stepDescription);
            }
        }
        // 规则 3: 验证操作
        else if (lowerDesc.contains("验证") || lowerDesc.contains("检查") ||
                lowerDesc.contains("verify") || lowerDesc.contains("check") ||
                lowerDesc.contains("assert")) {
            instruction = new TestInstruction();
            instruction.setAction("aiAction");
            instruction.setTarget(stepDescription);
        }
        // 规则 4: 等待操作
        else if (lowerDesc.contains("等待") || lowerDesc.contains("wait")) {
            instruction = parseWaitInstruction(stepDescription);
        }
        // 回退：使用 aiAction
        else {
            instruction = new TestInstruction();
            instruction.setAction("aiAction");
            instruction.setTarget(stepDescription);
            logger.warn("未识别特定意图，使用 aiAction: {}", stepDescription);
        }

        if (instruction != null) {
            instruction.setStepIndex(rowIndex);
            instruction.setSubStepIndex(subIndex);
            instruction.setStepDescription(stepDescription);
        }

        return instruction;
    }

    /**
     * 解析点击指令
     */
    private TestInstruction parseClickInstruction(String description) {
        TestInstruction instruction = new TestInstruction();
        instruction.setAction("aiTap");

        // 提取目标元素
        // 模式: "点击XXX" -> 提取 XXX
        Pattern pattern = Pattern.compile(
                "点击\\s*[「『\\[\"']?(.*?)[」』\\]\"']?(?:按钮|链接|图标|元素)?$"
        );
        Matcher matcher = pattern.matcher(description);

        if (matcher.find()) {
            String target = matcher.group(1).trim();
            if (!target.isEmpty()) {
                instruction.setTarget(target);
            } else {
                instruction.setTarget(description);
            }
        } else {
            // 回退：使用完整描述
            instruction.setTarget(description);
        }

        // 尝试生成 XPath（如果可能）
        String xpath = generateXPathHint(instruction.getTarget());
        if (xpath != null) {
            instruction.setXpath(xpath);
            logger.debug("为 '{}' 生成 XPath 提示: {}", instruction.getTarget(), xpath);
        }

        return instruction;
    }

    /**
     * 解析输入指令（增强版，支持多输入拆分）
     */
    private TestInstruction parseInputInstruction(String description) {
        TestInstruction instruction = new TestInstruction();
        instruction.setAction("aiInput");

        // 首先检查是否包含多个输入（使用引号的情况）
        List<String> quotedValues = new ArrayList<>();
        List<String> quotedFields = new ArrayList<>();

        // 提取所有引号中的值
        Pattern quotePattern = Pattern.compile("[\"'「『\\[\\\\]]([^\"'」』\\\\\\]]+)[\"'」』\\\\]]");
        Matcher quoteMatcher = quotePattern.matcher(description);
        while (quoteMatcher.find()) {
            quotedValues.add(quoteMatcher.group(1).trim());
        }

        // 提取字段名（在引号前面的文字）
        Pattern fieldPattern = Pattern.compile("([^，,和与及为:：\\s]*?)(?:为|:：)?\\s*[\"'「『\\[\\\\]]([^\"'」』\\\\\\]]+)[\"'」』\\\\]]");
        Matcher fieldMatcher = fieldPattern.matcher(description);
        while (fieldMatcher.find()) {
            String field = fieldMatcher.group(1).trim();
            if (!field.isEmpty() && !field.equals("输入")) {
                quotedFields.add(field);
            }
        }

        // 如果有多个引号值，说明这是一个复合步骤，应该返回null让调用者处理
        if (quotedValues.size() > 1) {
            logger.info("检测到多输入步骤，将在上级方法中拆分: {}", description);
            // 返回null，表示这不是一个简单的单输入步骤
            return null;
        }

        // 模式 1: "输入XXX为「YYY」" 或 "输入XXX为YYY"
        Pattern pattern1 = Pattern.compile(
                "(?:输入|填写)\\s*([^为:：]+)\\s*(?:为|:：)\\s*[\"'「『\\[\\\\]]([^\"'」』\\\\\\]]+)[\"'」』\\\\]]?"
        );
        Matcher matcher1 = pattern1.matcher(description);
        if (matcher1.find()) {
            instruction.setTarget(matcher1.group(1).trim());
            instruction.setValue(matcher1.group(2).trim());
            return instruction;
        }

        // 模式 2: "在XXX输入YYY" 或 "在XXX中输入YYY"
        Pattern pattern2 = Pattern.compile(
                "在\\s*[「『\\[\"']?([^」』\\]\"'中]+)[」』\\]\"']?(?:中)?\\s*(?:输入|填写)\\s*[「『\\[\"']?([^」』\\]\"']+)[」』\\]\"']?"
        );
        Matcher matcher2 = pattern2.matcher(description);
        if (matcher2.find()) {
            instruction.setTarget(matcher2.group(1).trim());
            instruction.setValue(matcher2.group(2).trim());
            return instruction;
        }

        // 模式 3: "输入YYY到XXX"
        Pattern pattern3 = Pattern.compile(
                "(?:输入|填写)\\s*[「『\\[\"']?([^」』\\]\"'到至]+)[」』\\]\"']?\\s*(?:到|至|in|into)\\s*[「『\\[\"']?([^」』\\]\"']+)[」』\\]\"']?"
        );
        Matcher matcher3 = pattern3.matcher(description);
        if (matcher3.find()) {
            instruction.setValue(matcher3.group(1).trim());
            instruction.setTarget(matcher3.group(2).trim());
            return instruction;
        }

        // 回退：如果只有一个引号值
        if (quotedValues.size() == 1) {
            instruction.setValue(quotedValues.get(0));
            // 从描述中提取字段名
            String target = description.replaceAll("[\"'「『\\[\\\\]]([^\"'」』\\\\\\]]+)[\"'」』\\\\]]", "")
                    .replaceAll("输入|填写", "")
                    .replaceAll("为|:：", "")
                    .trim();
            if (!target.isEmpty()) {
                instruction.setTarget(target);
            } else {
                instruction.setTarget("输入框"); // 默认目标
            }
            return instruction;
        } else {
            // 完全无法解析，使用 aiAction
            instruction.setAction("aiAction");
            instruction.setTarget(description);
        }

        return instruction;
    }

    /**
     * 解析等待指令
     */
    private TestInstruction parseWaitInstruction(String description) {
        TestInstruction instruction = new TestInstruction();
        instruction.setAction("wait");

        // 提取等待时间（毫秒）
        Pattern pattern = Pattern.compile("(\\d+)\\s*(?:毫秒|ms|秒|s)");
        Matcher matcher = pattern.matcher(description);

        if (matcher.find()) {
            String value = matcher.group(1);
            String unit = matcher.group(0);

            int ms = Integer.parseInt(value);
            if (unit.contains("秒") && !unit.contains("毫")) {
                ms *= 1000;
            }

            instruction.setTarget(String.valueOf(ms));
        } else {
            instruction.setTarget("1000"); // 默认 1 秒
        }

        return instruction;
    }

    /**
     * 尝试生成 XPath 提示（基于常见模式）
     */
    private String generateXPathHint(String target) {
        // 如果目标是纯文本，生成基于文本的 XPath
        if (target.matches("[\\u4e00-\\u9fa5a-zA-Z0-9 ]+")) {
            // 按钮
            if (target.contains("按钮") || target.toLowerCase().contains("button")) {
                String text = target.replace("按钮", "").replace("button", "").trim();
                return String.format("//button[contains(text(), '%s')]", text);
            }
            // 链接
            if (target.contains("链接") || target.toLowerCase().contains("link")) {
                String text = target.replace("链接", "").replace("link", "").trim();
                return String.format("//a[contains(text(), '%s')]", text);
            }
            // 通用
            return String.format("//*[contains(text(), '%s')]", target);
        }

        return null; // 无法生成，返回 null
    }

    /**
     * 从描述中提取 URL（增强版，支持更多格式）
     */
    private String extractURLFromDescription(String description) {
        // 模式1: 标准 URL 格式
        Pattern pattern1 = Pattern.compile("(https?://[^\\s，,；;）)\"']+)");
        Matcher matcher1 = pattern1.matcher(description);
        if (matcher1.find()) {
            String url = matcher1.group(1);
            // 移除末尾的标点符号
            url = url.replaceAll("[，,。.；;）)]+$", "");
            return url;
        }

        // 模式2: "打开/访问/导航到 XXX"
        Pattern pattern2 = Pattern.compile(
                "(?:导航到|打开|访问|进入)\\s*[「『\\[\"']?(https?://[^」』\\]\"'\\s，,]+)[」』\\]\"']?"
        );
        Matcher matcher2 = pattern2.matcher(description);
        if (matcher2.find()) {
            return matcher2.group(1);
        }

        return null;
    }

    /**
     * 验证是否是有效的 URL
     */
    private boolean isValidURL(String url) {
        if (url == null || url.trim().isEmpty()) {
            return false;
        }
        return url.trim().matches("^https?://.*");
    }

    /**
     * 查找列索引（支持多个可能的列名）
     */
    private int findColumnIndex(List<String> headers, String... possibleNames) {
        for (int i = 0; i < headers.size(); i++) {
            String header = headers.get(i).toLowerCase();
            for (String name : possibleNames) {
                if (header.contains(name.toLowerCase())) {
                    return i;
                }
            }
        }
        return -1;
    }

    /**
     * 获取单元格文本
     */
    private String getCellText(XWPFTableRow row, int cellIndex) {
        if (cellIndex < 0 || cellIndex >= row.getTableCells().size()) {
            return "";
        }
        return row.getTableCells().get(cellIndex).getText().trim();
    }
}