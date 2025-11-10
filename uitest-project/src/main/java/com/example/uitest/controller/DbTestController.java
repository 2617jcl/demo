package com.example.uitest.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDateTime;
import java.util.*;

/**
 * 数据库测试控制器
 */
@RestController
@RequestMapping("/api/v1/dbtest")
@CrossOrigin(origins = {"http://localhost:8080", "http://localhost:3000", "http://127.0.0.1:8080", "http://localhost:5173", "http://127.0.0.1:5173"})
public class DbTestController {

    @Autowired
    private DataSource dataSource;

    /**
     * 测试数据库连接
     */
    @GetMapping("/connection")
    public ResponseEntity<Map<String, Object>> testConnection() {
        Map<String, Object> response = new HashMap<>();
        try (Connection connection = dataSource.getConnection()) {
            // 测试数据库连接
            boolean isValid = connection.isValid(5);

            if (isValid) {
                // 查询表数量
                try (ResultSet rs = connection.getMetaData().getTables(null, null, "%", new String[]{"TABLE"})) {
                    int tableCount = 0;
                    while (rs.next()) {
                        tableCount++;
                    }

                    response.put("success", true);
                    response.put("message", "数据库连接成功");
                    response.put("tableCount", tableCount);
                    response.put("timestamp", LocalDateTime.now());
                    return ResponseEntity.ok(response);
                }
            }
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "数据库连接失败: " + e.getMessage());
            response.put("timestamp", LocalDateTime.now());
            return ResponseEntity.status(500).body(response);
        }

        response.put("success", false);
        response.put("message", "数据库连接验证失败");
        return ResponseEntity.status(500).body(response);
    }

    /**
     * 创建测试数据
     */
    @PostMapping("/create")
    public ResponseEntity<Map<String, Object>> createTestData() {
        Map<String, Object> response = new HashMap<>();
        try (Connection connection = dataSource.getConnection()) {
            String id = UUID.randomUUID().toString();
            String name = "测试用例_" + System.currentTimeMillis();
            String sql = "INSERT INTO test_cases (id, name, target_url, priority, create_time, update_time) VALUES (?, ?, ?, ?, ?, ?)";

            try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
                pstmt.setString(1, id);
                pstmt.setString(2, name);
                pstmt.setString(3, "https://example.com");
                pstmt.setString(4, "MEDIUM");
                pstmt.setObject(5, LocalDateTime.now());
                pstmt.setObject(6, LocalDateTime.now());

                int result = pstmt.executeUpdate();

                response.put("success", true);
                response.put("message", "创建测试数据成功");
                response.put("id", id);
                response.put("affectedRows", result);
                return ResponseEntity.ok(response);
            }
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "创建失败: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    /**
     * 查询测试数据
     */
    @GetMapping("/list")
    public ResponseEntity<Map<String, Object>> listTestData() {
        Map<String, Object> response = new HashMap<>();
        List<Map<String, Object>> testCases = new ArrayList<>();

        try (Connection connection = dataSource.getConnection()) {
            String sql = "SELECT id, name, target_url, priority, create_time, update_time FROM test_cases ORDER BY create_time DESC LIMIT 10";

            try (PreparedStatement pstmt = connection.prepareStatement(sql);
                 ResultSet rs = pstmt.executeQuery()) {

                while (rs.next()) {
                    Map<String, Object> testCase = new HashMap<>();
                    testCase.put("id", rs.getString("id"));
                    testCase.put("name", rs.getString("name"));
                    testCase.put("targetUrl", rs.getString("target_url"));
                    testCase.put("priority", rs.getString("priority"));
                    testCase.put("createTime", rs.getTimestamp("create_time"));
                    testCase.put("updateTime", rs.getTimestamp("update_time"));
                    testCases.add(testCase);
                }

                response.put("success", true);
                response.put("data", testCases);
                response.put("count", testCases.size());
                return ResponseEntity.ok(response);
            }
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "查询失败: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
}