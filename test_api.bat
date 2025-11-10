@echo off
echo ====================================
echo 测试API功能
echo ====================================
echo.

set BASE_URL=http://localhost:8081

echo 1. 测试获取测试用例列表...
curl -s -X GET %BASE_URL%/api/v1/testcases/list -H "Content-Type: application/json" >nul 2>&1
if %errorlevel% == 0 (
    echo    [成功] - 接口可以访问
) else (
    echo    [失败] - 接口无法访问
)

echo.
echo 2. 测试获取参数化测试用例...
curl -s -X GET %BASE_URL%/api/v1/parametric-tests/list -H "Content-Type: application/json" >nul 2>&1
if %errorlevel% == 0 (
    echo    [成功] - 参数化测试接口可以访问
) else (
    echo    [失败] - 参数化测试接口无法访问
)

echo.
echo 3. 测试获取批量执行结果...
curl -s -X GET %BASE_URL%/api/v1/executions/batch-results -H "Content-Type: application/json" >nul 2>&1
if %errorlevel% == 0 (
    echo    [成功] - 批量结果接口可以访问
) else (
    echo    [失败] - 批量结果接口无法访问
)

echo.
echo 4. 测试步骤执行接口...
echo {"action":"navigate","target":"https://example.com","value":"","stepDescription":"测试步骤"} > temp_step.json
curl -s -X POST %BASE_URL%/api/v1/steps/execute -H "Content-Type: application/json" -d @temp_step.json >nul 2>&1
if %errorlevel% == 0 (
    echo    [成功] - 步骤执行接口可以访问
) else (
    echo    [失败] - 步骤执行接口无法访问
)
del temp_step.json

echo.
echo ====================================
echo 测试完成！
echo ====================================
pause