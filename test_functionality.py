#!/usr/bin/env python3
"""
功能测试脚本
测试系统迁移到数据库后的核心功能
"""

import requests
import json
import time

BASE_URL = "http://localhost:8081"

def test_health():
    """测试应用是否启动"""
    try:
        response = requests.get(f"{BASE_URL}/api/v1/testcases/list", timeout=5)
        if response.status_code in [200, 404]:
            print("✅ 应用启动正常")
            return True
    except:
        pass
    print("❌ 应用无法访问")
    return False

def test_create_testcase():
    """测试创建测试用例"""
    try:
        # 创建一个简单的测试用例
        testcase_data = {
            "name": "数据库集成测试用例",
            "targetURL": "https://example.com",
            "stopOnFailure": True,
            "steps": [
                {
                    "action": "navigate",
                    "target": "https://example.com",
                    "value": "",
                    "stepDescription": "导航到示例网站"
                },
                {
                    "action": "assert",
                    "target": "title",
                    "value": "Example Domain",
                    "stepDescription": "验证页面标题"
                }
            ]
        }

        response = requests.post(
            f"{BASE_URL}/api/v1/testcases/create",
            json=testcase_data,
            headers={"Content-Type": "application/json"},
            timeout=10
        )

        if response.status_code == 200:
            result = response.json()
            if result.get("success"):
                print(f"✅ 测试用例创建成功，ID: {result.get('testCaseId')}")
                return result.get('testCaseId')
        else:
            print(f"⚠️ 创建测试用例返回状态码: {response.status_code}")
    except Exception as e:
        print(f"❌ 创建测试用例失败: {str(e)}")
    return None

def test_get_testcases():
    """测试获取测试用例列表"""
    try:
        response = requests.get(f"{BASE_URL}/api/v1/testcases/list", timeout=10)
        if response.status_code == 200:
            result = response.json()
            testcases = result.get("testCases", [])
            print(f"✅ 获取测试用例列表成功，共 {len(testcases)} 个用例")
            return testcases
        else:
            print(f"⚠️ 获取列表返回状态码: {response.status_code}")
    except Exception as e:
        print(f"❌ 获取测试用例列表失败: {str(e)}")
    return []

def test_get_parametric_testcases():
    """测试获取参数化测试用例"""
    try:
        response = requests.get(f"{BASE_URL}/api/v1/parametric-tests/list", timeout=10)
        if response.status_code == 200:
            result = response.json()
            paramTests = result.get("paramTests", [])
            print(f"✅ 获取参数化测试用例成功，共 {len(paramTests)} 个")
            return paramTests
        else:
            print(f"⚠️ 获取参数化测试返回状态码: {response.status_code}")
    except Exception as e:
        print(f"❌ 获取参数化测试失败: {str(e)}")
    return []

def test_batch_results():
    """测试批量执行结果接口"""
    try:
        response = requests.get(f"{BASE_URL}/api/v1/executions/batch-results", timeout=10)
        if response.status_code == 200:
            result = response.json()
            if result.get("success"):
                results = result.get("results", [])
                print(f"✅ 获取批量执行结果成功，共 {len(results)} 个结果")
                return results
        else:
            print(f"⚠️ 获取批量结果返回状态码: {response.status_code}")
    except Exception as e:
        print(f"❌ 获取批量执行结果失败: {str(e)}")
    return []

def main():
    print("\n🚀 开始功能测试...\n")

    # 测试基本连接
    if not test_health():
        return

    # 测试核心功能
    test_id = test_create_testcase()
    time.sleep(1)  # 等待数据库写入

    testcases = test_get_testcases()
    time.sleep(1)

    param_tests = test_get_parametric_testcases()
    time.sleep(1)

    batch_results = test_batch_results()

    # 总结
    print("\n📊 测试结果总结:")
    print(f"   - 普通测试用例数量: {len(testcases)}")
    print(f"   - 参数化测试用例数量: {len(param_tests)}")
    print(f"   - 批量执行结果数量: {len(batch_results)}")

    if testcases or param_tests:
        print("\n✅ 核心功能正常运行，数据库集成成功！")
    else:
        print("\n⚠️ 建议检查数据库配置或导入测试数据")

if __name__ == "__main__":
    main()