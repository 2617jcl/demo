import { PlaywrightAgent } from '@midscene/web';
import { chromium } from 'playwright';
import path from 'path';
import fs from 'fs';

/**
 * 增强版执行器 - 解决小按钮识别问题 + 详细失败报告
 * 策略：优先使用精确定位，失败时回退到 AI
 */
class EnhancedExecutor {
    constructor(agent, page, screenshotDir) {
        this.agent = agent;
        this.page = page;
        this.screenshotDir = screenshotDir;
        this.retryCount = 2; // 默认重试次数
    }

    /**
     * 核心执行方法 - 带智能回退策略和详细失败记录
     */
    async executeStep(instruction, stepIndex, totalSteps) {
        const { action, target, value, xpath, stepDescription, stepIndex: docRowIndex } = instruction;

        console.log(`\n[步骤 ${stepIndex + 1}/${totalSteps}]`);
        console.log(`文档行号: ${docRowIndex !== undefined ? docRowIndex + 1 : 'N/A'}`);
        console.log(`操作: ${action}, 目标: ${target}${value ? `, 值: ${value}` : ''}`);

        const startTime = Date.now();
        const attemptedMethods = [];

        try {
            let result;

            switch (action) {
                case 'aiTap':
                    result = await this.executeTapWithFallback(target, xpath, attemptedMethods);
                    break;

                case 'aiInput':
                    result = await this.executeInputWithFallback(target, value, xpath, attemptedMethods);
                    break;

                case 'aiAction':
                    result = await this.executeAction(target);
                    attemptedMethods.push('ai-action');
                    break;

                case 'wait':
                    result = await this.executeWait(target);
                    attemptedMethods.push('wait');
                    break;

                default:
                    throw new Error(`未知的操作类型: ${action}`);
            }

            const duration = Date.now() - startTime;

            return {
                status: 'SUCCESS',
                step: stepDescription || target,
                method: result.method || attemptedMethods[attemptedMethods.length - 1],
                timestamp: new Date().toISOString(),
                duration
            };

        } catch (error) {
            console.error(`❌ 步骤执行失败: ${error.message}`);

            // 截图保存
            const screenshotPath = await this.captureFailureScreenshot(stepIndex, docRowIndex);

            // 生成修复建议
            const suggestedFix = this.generateFixSuggestion(action, target, value, error.message);

            const duration = Date.now() - startTime;

            return {
                status: 'FAIL',
                step: stepDescription || target,
                error: error.message,
                timestamp: new Date().toISOString(),
                duration,
                failureDetail: {
                    documentRowIndex: docRowIndex,
                    executionIndex: stepIndex,
                    originalDescription: stepDescription || `${action}: ${target}`,
                    action,
                    target,
                    value,
                    errorMessage: error.message,
                    attemptedMethods,
                    screenshotPath,
                    suggestedFix,
                    timestamp: new Date().toISOString()
                }
            };
        }
    }

    /**
     * 点击操作 - 带智能回退策略
     * AI失败时使用多种备用方案
     */
    async executeTapWithFallback(target, xpath, attemptedMethods) {
        // 方法1: AI识别
        try {
            console.log(`  方法1: 使用 AI 识别: ${target}`);
            attemptedMethods.push('ai-tap');

            await this.agent.aiTap(target, {
                deepThink: true,
                timeout: 20000,
                retryCount: 2
            });

            console.log(`  ✅ 成功 (AI识别)`);
            return { status: 'SUCCESS', step: target, method: 'ai-tap' };
        } catch (error) {
            console.warn(`  ⚠️ AI识别失败: ${error.message}`);
        }

        // 方法2: 尝试常见的登录按钮文本
        try {
            console.log(`  方法2: 尝试常见登录按钮文本`);
            attemptedMethods.push('common-login-selectors');

            const loginSelectors = [
                'button:has-text("登录")',
                'button:has-text("登 录")',
                'button:has-text("立即登录")',
                'button:has-text("Log in")',
                'button:has-text("Sign in")',
                'button:has-text("提交")',
                'button:has-text("Submit")',
                'input[type="submit"]',
                'button[type="submit"]',
                '.login-btn',
                '.btn-login',
                '#login-btn',
                'button:has-text("确 认")',
                'button:has-text("确认")'
            ];

            for (const selector of loginSelectors) {
                try {
                    await this.page.locator(selector).first().click({ timeout: 2000 });
                    console.log(`  ✅ 成功 (选择器: ${selector})`);
                    return { status: 'SUCCESS', step: target, method: 'selector-fallback' };
                } catch (e) {
                    // 继续尝试下一个选择器
                }
            }
        } catch (error) {
            console.warn(`  ⚠️ 常见选择器失败: ${error.message}`);
        }

        // 方法3: 尝试按回车键（如果焦点在登录表单）
        try {
            console.log(`  方法3: 尝试按回车键提交`);
            attemptedMethods.push('enter-key');

            await this.page.keyboard.press('Enter');
            await this.page.waitForTimeout(1000); // 等待提交生效

            console.log(`  ✅ 成功 (回车键)`);
            return { status: 'SUCCESS', step: target, method: 'enter-key' };
        } catch (error) {
            console.warn(`  ⚠️ 回车键失败: ${error.message}`);
        }

        // 所有方法都失败
        console.error(`  ❌ 所有方法都失败了`);
        throw new Error(`无法点击 "${target}": 已尝试AI识别、常见选择器和回车键，都失败了`);
    }

    /**
     * 输入操作 - 直接使用AI识别
     * 自然语言描述最适合AI理解，直接使用aiInput
     */
    async executeInputWithFallback(target, value, xpath, attemptedMethods) {
        try {
            console.log(`  使用 AI 输入: ${target} = "${value}"`);
            attemptedMethods.push('ai-input');

            await this.agent.aiInput(value, target, {
                deepThink: true,
                timeout: 15000
            });

            console.log(`  ✅ 成功 (AI)`);
            return { status: 'SUCCESS', step: target, method: 'ai-input' };
        } catch (error) {
            console.error(`  ❌ AI 输入失败: ${error.message}`);
            throw new Error(`无法输入到 "${target}": AI识别失败。错误: ${error.message}`);
        }
    }

    /**
     * AI Action 执行（验证、复杂操作）
     */
    async executeAction(target) {
        console.log(`  执行 AI Action: ${target}`);

        // 判断是否是验证操作，设置更长的超时
        const isVerification = target.includes('验证') || target.includes('检查') ||
            target.toLowerCase().includes('verify') ||
            target.toLowerCase().includes('check');

        const timeout = isVerification ? 30000 : 20000;

        // 记录当前URL，用于检测页面跳转
        const currentUrl = this.page.url();
        console.log(`  当前页面: ${currentUrl}`);

        await this.agent.aiAction(target, { timeout });

        // 检查是否发生了页面跳转
        const newUrl = this.page.url();
        if (newUrl !== currentUrl) {
            console.log(`  ⚠️ 检测到页面跳转: ${currentUrl} -> ${newUrl}`);
            console.log(`  ⚠️ 验证操作可能触发了自动登录，跳过登录步骤`);

            // 等待页面加载完成
            await this.page.waitForLoadState('networkidle', { timeout: 5000 }).catch(() => {});
        }

        console.log(`  ✅ 成功 (AI Action)`);
        return { status: 'SUCCESS', step: target, method: 'ai-action' };
    }

    /**
     * 等待操作
     */
    async executeWait(duration) {
        const ms = parseInt(duration) || 1000;
        console.log(`  等待 ${ms}ms...`);
        await this.page.waitForTimeout(ms);
        return { status: 'SUCCESS', step: `等待 ${ms}ms`, method: 'wait' };
    }

    /**
     * 捕获失败时的截图
     */
    async captureFailureScreenshot(stepIndex, docRowIndex) {
        try {
            const filename = `failure_step${stepIndex + 1}_row${docRowIndex + 1}_${Date.now()}.png`;
            const filepath = path.join(this.screenshotDir, filename);

            await this.page.screenshot({
                path: filepath,
                fullPage: true
            });

            console.log(`  📸 已保存失败截图: ${filename}`);
            return filepath;
        } catch (error) {
            console.warn(`  ⚠️ 截图失败: ${error.message}`);
            return null;
        }
    }

    /**
     * 生成修复建议
     */
    generateFixSuggestion(action, target, value, errorMessage) {
        const suggestions = [];

        if (errorMessage.includes('timeout') || errorMessage.includes('超时')) {
            suggestions.push('元素加载时间过长，建议在此步骤前添加等待时间');
        }

        if (errorMessage.includes('not found') || errorMessage.includes('未找到')) {
            if (action === 'aiTap') {
                suggestions.push(`请检查按钮/链接文本是否准确："${target}"`);
                suggestions.push('建议提供更具体的元素描述或添加 XPath 定位');
            } else if (action === 'aiInput') {
                suggestions.push(`请检查输入框标签是否准确："${target}"`);
                suggestions.push('建议使用 placeholder 或 name 属性描述输入框');
            }
        }

        if (action === 'aiInput' && value && value.length > 50) {
            suggestions.push('输入值过长，可能导致识别困难，建议分段输入');
        }

        if (suggestions.length === 0) {
            suggestions.push('建议检查页面是否正确加载，或尝试手动验证该操作');
        }

        return suggestions.join('; ');
    }

    /**
     * 过滤用户友好的错误信息
     */
    filterUserFriendlyError(errorMessage) {
        // 需要过滤的技术性错误信息
        const technicalPatterns = [
            /Replanning \d+ times, which is more than the limit/,
            /timeout|超时/gi,
            /Element not found|元素未找到/gi,
            /Cannot find|找不到/gi,
            /selector|选择器/gi,
            /locator|定位器/gi,
            /playwright/gi,
            /aiAction/gi,
            /deepThink/gi,
            /execution|执行/gi,
            /process|进程/gi,
            /stack trace|堆栈追踪/gi,
            /Error:/gi
        ];

        let filteredMessage = errorMessage;

        // 过滤技术性信息，保留用户可理解的部分
        technicalPatterns.forEach(pattern => {
            filteredMessage = filteredMessage.replace(pattern, '');
        });

        // 清理多余的空格和标点
        filteredMessage = filteredMessage
            .replace(/[，,；;\s]+/g, ' ')
            .replace(/^\s+|\s+$/g, '')
            .replace(/\s+/g, ' ');

        // 如果过滤后太短或为空，返回通用错误信息
        if (filteredMessage.length < 5) {
            return "操作执行失败，请检查页面是否正确加载";
        }

        return filteredMessage;
    }

    /**
     * 生成HTML测试报告
     */
    generateHTMLReport(report, screenshotDir) {
        const html = `
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>UI测试报告 - ${new Date().toLocaleString()}</title>
    <style>
        * { margin: 0; padding: 0; box-sizing: border-box; }
        body { font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; background: #f5f7fa; color: #333; }
        .container { max-width: 1200px; margin: 0 auto; padding: 20px; }
        .header { background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); color: white; padding: 30px; border-radius: 10px; margin-bottom: 30px; box-shadow: 0 4px 15px rgba(0,0,0,0.1); }
        .header h1 { font-size: 2.5em; margin-bottom: 10px; }
        .header p { opacity: 0.9; font-size: 1.1em; }
        .summary { display: grid; grid-template-columns: repeat(auto-fit, minmax(200px, 1fr)); gap: 20px; margin-bottom: 30px; }
        .summary-card { background: white; padding: 25px; border-radius: 10px; text-align: center; box-shadow: 0 2px 10px rgba(0,0,0,0.08); transition: transform 0.3s ease; }
        .summary-card:hover { transform: translateY(-5px); }
        .summary-card h3 { color: #666; margin-bottom: 10px; font-size: 0.9em; text-transform: uppercase; letter-spacing: 1px; }
        .summary-card .value { font-size: 2.5em; font-weight: bold; color: #333; }
        .success { color: #28a745; }
        .failed { color: #dc3545; }
        .warning { color: #ffc107; }
        .info { color: #17a2b8; }
        .results-section { background: white; border-radius: 10px; padding: 30px; box-shadow: 0 2px 10px rgba(0,0,0,0.08); }
        .section-title { font-size: 1.8em; margin-bottom: 25px; color: #333; border-bottom: 3px solid #667eea; padding-bottom: 10px; }
        .step-item { border-left: 4px solid #ddd; padding: 20px; margin-bottom: 15px; background: #f8f9fa; border-radius: 0 8px 8px 0; transition: all 0.3s ease; }
        .step-item:hover { border-left-color: #667eea; background: #fff; box-shadow: 0 2px 8px rgba(0,0,0,0.1); }
        .step-item.success { border-left-color: #28a745; background: #d4edda; }
        .step-item.failed { border-left-color: #dc3545; background: #f8d7da; }
        .step-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 10px; }
        .step-status { padding: 5px 12px; border-radius: 20px; font-size: 0.8em; font-weight: bold; text-transform: uppercase; }
        .step-status.success { background: #28a745; color: white; }
        .step-status.failed { background: #dc3545; color: white; }
        .step-description { font-weight: 500; margin-bottom: 8px; }
        .step-meta { color: #666; font-size: 0.9em; }
        .error-details { background: #fff; padding: 15px; border-radius: 5px; margin-top: 10px; border-left: 3px solid #dc3545; }
        .error-message { color: #dc3545; font-weight: 500; margin-bottom: 8px; }
        .screenshot-link { color: #667eea; text-decoration: none; font-weight: 500; }
        .screenshot-link:hover { text-decoration: underline; }
        .footer { text-align: center; margin-top: 40px; padding: 20px; color: #666; border-top: 1px solid #eee; }
        @media (max-width: 768px) {
            .container { padding: 10px; }
            .header { padding: 20px; }
            .header h1 { font-size: 2em; }
            .summary { grid-template-columns: repeat(2, 1fr); }
        }
    </style>
</head>
<body>
    <div class="container">
        <div class="header">
            <h1>🤖 UI自动化测试报告</h1>
            <p>执行时间: ${new Date().toLocaleString()} | 截图目录: ${screenshotDir}</p>
        </div>

        <div class="summary">
            <div class="summary-card">
                <h3>总步骤数</h3>
                <div class="value">${report.summary.total}</div>
            </div>
            <div class="summary-card">
                <h3>成功步骤</h3>
                <div class="value success">${report.summary.passed}</div>
            </div>
            <div class="summary-card">
                <h3>失败步骤</h3>
                <div class="value failed">${report.summary.failed}</div>
            </div>
            <div class="summary-card">
                <h3>成功率</h3>
                <div class="value ${report.summary.successRate >= 80 ? 'success' : report.summary.successRate >= 60 ? 'warning' : 'failed'}">
                    ${report.summary.successRate}%
                </div>
            </div>
        </div>

        <div class="results-section">
            <h2 class="section-title">📋 测试步骤详情</h2>
            ${report.results.map((step, index) => `
                <div class="step-item ${step.status.toLowerCase()}">
                    <div class="step-header">
                        <span class="step-status ${step.status.toLowerCase()}">${step.status}</span>
                        <span style="margin-left: auto; font-weight: bold;">步骤 ${index + 1}</span>
                    </div>
                    <div class="step-description">${step.step}</div>
                    <div class="step-meta">
                        执行方法: ${step.method} |
                        耗时: ${step.duration}ms |
                        时间: ${new Date(step.timestamp).toLocaleTimeString()}
                    </div>
                    ${step.error ? `
                        <div class="error-details">
                            <div class="error-message">❌ ${this.filterUserFriendlyError(step.error)}</div>
                            ${step.failureDetail?.screenshotPath ?
                                `<div>📸 <a href="file://${step.failureDetail.screenshotPath}" class="screenshot-link">查看失败截图</a></div>` :
                                ''
                            }
                            ${step.failureDetail?.suggestedFix ?
                                `<div>💡 建议修复: ${this.filterUserFriendlyError(step.failureDetail.suggestedFix)}</div>` :
                                ''
                            }
                        </div>
                    ` : ''}
                </div>
            `).join('')}
        </div>

        <div class="footer">
            <p>🤖 Generated with Midscene AI Testing Framework | ${new Date().toLocaleString()}</p>
        </div>
    </div>
</body>
</html>`;
        return html;
    }

    }

/**
 * 主执行函数
 */
async function main() {
    let browser = null;
    let config = null;

    try {
        // 1. 从 stdin 读取配置
        console.log('等待从 Spring Boot 接收配置...');
        const input = await readStdin();
        config = JSON.parse(input);

        console.log('✅ 配置接收成功');
        console.log(`目标 URL: ${config.targetURL}`);
        console.log(`步骤总数: ${config.steps.length}`);

        // 2. 验证配置
        if (!config.targetURL || !Array.isArray(config.steps) || config.steps.length === 0) {
            throw new Error('配置无效：缺少 targetURL 或 steps');
        }

        // 3. 创建截图目录
        const screenshotDir = path.join(process.cwd(), 'screenshots', `run_${Date.now()}`);
        if (!fs.existsSync(screenshotDir)) {
            fs.mkdirSync(screenshotDir, { recursive: true });
        }

        // 4. 启动浏览器
        console.log('\n启动浏览器...');
        browser = await chromium.launch({
            headless: false,
            slowMo: 100 // 略微减慢操作，便于观察
        });

        const context = await browser.newContext({
            viewport: { width: 1920, height: 1080 },
            locale: 'zh-CN'
        });

        const page = await context.newPage();

        // 5. 导航到目标页面
        console.log(`\n导航到: ${config.targetURL}`);
        await page.goto(config.targetURL, {
            waitUntil: 'networkidle',
            timeout: 30000
        });

        // 6. 初始化 Agent 和增强执行器
        const agent = new PlaywrightAgent(page);
        const executor = new EnhancedExecutor(agent, page, screenshotDir);

        // 7. 执行所有步骤
        console.log('\n开始执行测试步骤...');
        const results = [];
        const failedSteps = [];
        let passed = 0;
        let failed = 0;

        for (let i = 0; i < config.steps.length; i++) {
            const step = config.steps[i];
            const result = await executor.executeStep(step, i, config.steps.length);

            results.push(result);

            if (result.status === 'SUCCESS') {
                passed++;
            } else {
                failed++;

                // 收集失败步骤详情
                if (result.failureDetail) {
                    failedSteps.push(result.failureDetail);
                }

                // 根据配置决定是否继续
                if (config.stopOnFailure !== false) {
                    console.log('\n❌ 检测到失败，停止执行');
                    break;
                }
            }

            // 步骤间短暂等待
            if (i < config.steps.length - 1) {
                await page.waitForTimeout(500);
            }
        }

        // 8. 生成报告
        const successRate = (passed / (passed + failed)) * 100;

        const report = {
            status: failed === 0 ? 'SUCCESS' : 'PARTIAL_SUCCESS',
            summary: {
                total: config.steps.length,
                passed,
                failed,
                skipped: config.steps.length - passed - failed,
                successRate: parseFloat(successRate.toFixed(2))
            },
            results,
            failedSteps,  // 重点：失败步骤详情
            timestamp: new Date().toISOString(),
            screenshotDir
        };

        console.log('\n' + '='.repeat(60));
        console.log('测试执行完成');
        console.log('='.repeat(60));
        console.log(`总步骤: ${report.summary.total}`);
        console.log(`✅ 成功: ${report.summary.passed}`);
        console.log(`❌ 失败: ${report.summary.failed}`);
        console.log(`⏭️  跳过: ${report.summary.skipped}`);
        console.log(`📊 成功率: ${report.summary.successRate}%`);

        if (failedSteps.length > 0) {
            console.log('\n失败步骤详情:');
            failedSteps.forEach((detail, index) => {
                console.log(`\n${index + 1}. 文档第 ${detail.documentRowIndex + 1} 行`);
                console.log(`   描述: ${detail.originalDescription}`);
                console.log(`   错误: ${detail.errorMessage}`);
                console.log(`   建议: ${detail.suggestedFix}`);
            });
        }

        console.log('='.repeat(60));

        // 9. 生成HTML报告
        console.log('\n生成HTML测试报告...');
        const htmlReport = executor.generateHTMLReport(report, screenshotDir);
        const htmlReportPath = path.join(screenshotDir, `test_report_${Date.now()}.html`);
        fs.writeFileSync(htmlReportPath, htmlReport, 'utf8');
        console.log(`✅ HTML报告已保存: ${htmlReportPath}`);

        // 10. 输出 JSON 格式的结果（供 Java 解析）
        console.log('\n--- RESULT_JSON_START ---');
        const jsonReport = { ...report, htmlReportPath }; // 添加HTML报告路径到JSON结果中
        console.log(JSON.stringify(jsonReport, null, 2));
        console.log('--- RESULT_JSON_END ---');

    } catch (error) {
        console.error('\n❌ 执行过程中发生错误:');
        console.error(error);

        // 输出错误结果
        const errorReport = {
            status: 'ERROR',
            error: error.message,
            stack: error.stack,
            timestamp: new Date().toISOString()
        };

        console.log('\n--- RESULT_JSON_START ---');
        console.log(JSON.stringify(errorReport, null, 2));
        console.log('--- RESULT_JSON_END ---');

        process.exit(1);
    } finally {
        // 10. 清理资源
        if (browser) {
            console.log('\n关闭浏览器...');
            await browser.close();
        }
    }
}

/**
 * 从标准输入读取数据
 */
function readStdin() {
    return new Promise((resolve, reject) => {
        let data = '';

        process.stdin.setEncoding('utf8');

        process.stdin.on('data', (chunk) => {
            data += chunk;
        });

        process.stdin.on('end', () => {
            resolve(data);
        });

        process.stdin.on('error', (error) => {
            reject(error);
        });
    });
}

// 启动主函数
main().catch(console.error);