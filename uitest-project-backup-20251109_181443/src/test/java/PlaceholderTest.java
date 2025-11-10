package com.example.uitest.test;

import java.util.HashMap;
import java.util.Map;

public class PlaceholderTest {
    public static void main(String[] args) {
        String template = "输入用户名为${username}，密码为${pwd}";
        Map<String, Object> params = new HashMap<>();
        params.put("username", "user");
        params.put("pwd", "123");

        System.out.println("原始文本: " + template);
        System.out.println("参数: " + params);
        System.out.println("参数类型: " + params.getClass());

        // 测试替换
        String result = template;
        for (Map.Entry<String, Object> entry : params.entrySet()) {
            String placeholder = "${" + entry.getKey() + "}";
            if (result.contains(placeholder)) {
                result = result.replace(placeholder, String.valueOf(entry.getValue()));
                System.out.println("替换 " + placeholder + " 为 " + entry.getValue());
            }
        }

        System.out.println("最终结果: " + result);
    }
}