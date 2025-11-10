-- UI自动化测试平台数据库表结构
-- 使用MySQL

-- 1. 测试用例表
CREATE TABLE IF NOT EXISTS test_cases (
    id VARCHAR(36) PRIMARY KEY,                    -- UUID主键
    name VARCHAR(255) NOT NULL,                    -- 测试用例名称
    case_id VARCHAR(100),                          -- 原始文档中的ID
    case_name VARCHAR(255),                        -- 原始文档中的名称
    module VARCHAR(100),                           -- 所属模块
    priority VARCHAR(20) DEFAULT 'MEDIUM',         -- 优先级(HIGH/MEDIUM/LOW)
    target_url TEXT NOT NULL,                      -- 目标URL
    stop_on_failure BOOLEAN DEFAULT TRUE,          -- 失败时是否停止
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_module (module),
    INDEX idx_priority (priority)
);

-- 2. 测试指令表
CREATE TABLE IF NOT EXISTS test_instructions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    test_case_id VARCHAR(36) NOT NULL,             -- 关联测试用例
    step_index INT NOT NULL,                       -- 步骤索引(顺序)
    action VARCHAR(50) NOT NULL,                   -- 操作类型(aiTap/aiInput/aiAction/wait)
    target TEXT NOT NULL,                          -- 目标元素描述
    value TEXT,                                    -- 输入值
    xpath TEXT,                                    -- XPath定位器
    step_description TEXT,                         -- 原始步骤描述
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_test_case_step (test_case_id, step_index)
);

-- 3. 参数化测试用例表
CREATE TABLE IF NOT EXISTS parameterized_test_cases (
    id VARCHAR(36) PRIMARY KEY,                    -- UUID主键
    name VARCHAR(255) NOT NULL,                    -- 测试用例名称
    target_url TEXT NOT NULL,                      -- 目标URL
    description TEXT,                              -- 描述
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_name (name)
);

-- 4. 测试数据集表
CREATE TABLE IF NOT EXISTS test_datasets (
    id VARCHAR(36) PRIMARY KEY,                    -- UUID主键
    param_test_case_id VARCHAR(36) NOT NULL,       -- 关联参数化测试用例
    name VARCHAR(255) NOT NULL,                    -- 数据集名称
    description TEXT,                              -- 描述
    parameters JSON NOT NULL,                      -- 参数键值对(JSON格式)
    is_active BOOLEAN DEFAULT TRUE,                -- 是否激活
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_param_test_case (param_test_case_id)
);

-- 5. 执行结果表
CREATE TABLE IF NOT EXISTS execution_results (
    id VARCHAR(36) PRIMARY KEY,                    -- UUID主键
    test_case_id VARCHAR(36),                      -- 测试用例ID(可选)
    param_test_case_id VARCHAR(36),                -- 参数化测试用例ID(可选)
    dataset_id VARCHAR(36),                        -- 使用的数据集ID
    dataset_name VARCHAR(255),                     -- 数据集名称
    status VARCHAR(20) NOT NULL,                   -- 执行状态
    start_time BIGINT,                             -- 开始时间戳
    end_time BIGINT,                               -- 结束时间戳
    duration BIGINT,                               -- 执行时长(毫秒)
    error_message TEXT,                            -- 全局错误信息
    html_report_path VARCHAR(500),                 -- HTML报告路径
    screenshot_dir VARCHAR(500),                   -- 截图目录
    total_steps INT DEFAULT 0,                     -- 总步骤数
    success_count INT DEFAULT 0,                   -- 成功数
    failure_count INT DEFAULT 0,                   -- 失败数
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_test_case (test_case_id),
    INDEX idx_param_test_case (param_test_case_id),
    INDEX idx_status (status),
    INDEX idx_create_time (create_time)
);

-- 6. 步骤批量执行结果表
CREATE TABLE IF NOT EXISTS step_batch_results (
    batch_id VARCHAR(36) PRIMARY KEY,              -- 批次ID
    test_case_id VARCHAR(36),                      -- 测试用例ID
    param_test_case_id VARCHAR(36),                -- 参数化测试用例ID
    dataset_id VARCHAR(36),                        -- 数据集ID
    dataset_name VARCHAR(255),                     -- 数据集名称
    status VARCHAR(20) NOT NULL,                   -- 批次状态
    start_time BIGINT,                             -- 开始时间
    end_time BIGINT,                               -- 结束时间
    duration BIGINT,                               -- 执行时长
    total_steps INT DEFAULT 0,                     -- 总步骤数
    success_count INT DEFAULT 0,                   -- 成功数
    failure_count INT DEFAULT 0,                   -- 失败数
    skipped_count INT DEFAULT 0,                   -- 跳过数
    execute_mode VARCHAR(20),                      -- 执行模式
    error_message TEXT,                            -- 错误信息
    screenshot_paths JSON,                         -- 截图路径列表
    html_report_path VARCHAR(500),                 -- HTML报告路径
    logs JSON,                                     -- 执行日志
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_test_case (test_case_id),
    INDEX idx_status (status),
    INDEX idx_create_time (create_time)
);

-- 7. 统一的步骤执行结果表
CREATE TABLE IF NOT EXISTS step_execution_results (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    -- 关联信息（二选一）
    execution_id VARCHAR(36),                      -- 完整测试执行ID
    batch_id VARCHAR(36),                          -- 批量执行ID

    -- 基础信息
    test_case_id VARCHAR(36),                      -- 测试用例ID
    step_index INT NOT NULL,                       -- 步骤索引
    step_description TEXT,                         -- 步骤描述
    document_row_index INT,                        -- 文档中的行号（原始位置）

    -- 执行信息
    status VARCHAR(20) NOT NULL,                   -- SUCCESS/FAILED/SKIPPED/TIMEOUT
    start_time BIGINT,
    end_time BIGINT,
    duration BIGINT,

    -- 步骤内容
    action VARCHAR(50),
    target TEXT,
    value TEXT,

    -- 错误信息（失败时填写）
    error_message TEXT,
    error_details TEXT,
    attempted_methods JSON,                        -- JSON数组
    repair_suggestion TEXT,

    -- 其他信息
    screenshot_path VARCHAR(500),
    execution_method VARCHAR(50),                  -- xpath/playwright/ai

    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    -- 索引
    INDEX idx_execution_step (execution_id, step_index),
    INDEX idx_batch_step (batch_id, step_index),
    INDEX idx_test_case (test_case_id),
    INDEX idx_status (status)
);

-- 8. 执行日志表
CREATE TABLE IF NOT EXISTS execution_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    execution_id VARCHAR(36),                      -- 执行ID
    batch_id VARCHAR(36),                          -- 批次ID
    step_result_id BIGINT,                         -- 步骤结果ID（可选）
    log_level VARCHAR(10) NOT NULL,                -- INFO/WARN/ERROR
    message TEXT NOT NULL,                         -- 日志内容
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_execution (execution_id),
    INDEX idx_batch (batch_id),
    INDEX idx_step_result (step_result_id),
    INDEX idx_create_time (create_time)
);