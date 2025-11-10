package com.example.uitest.controller;

import com.example.uitest.entity.TestCaseEntity;
import com.example.uitest.mapper.TestCaseMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * MyBatis-Plus测试控制器
 */
@RestController
@RequestMapping("/api/v1/mybatis")
@CrossOrigin(origins = {"http://localhost:8080", "http://localhost:3000", "http://127.0.0.1:8080", "http://localhost:5173", "http://127.0.0.1:5173"})
public class MyBatisTestController {

    @Autowired
    private TestCaseMapper testCaseMapper;

    /**
     * 测试MyBatis-Plus插入操作
     */
    @PostMapping("/insert")
    public ResponseEntity<Map<String, Object>> testInsert() {
        Map<String, Object> response = new HashMap<>();

        try {
            TestCaseEntity entity = new TestCaseEntity();
            entity.setId(UUID.randomUUID().toString());
            entity.setName("MyBatis-Plus测试用例_" + System.currentTimeMillis());
            entity.setTargetUrl("https://example.com/mybatis-test");
            entity.setPriority("HIGH");
            entity.setCreateTime(LocalDateTime.now());
            entity.setUpdateTime(LocalDateTime.now());

            int result = testCaseMapper.insert(entity);

            response.put("success", true);
            response.put("message", "MyBatis-Plus插入成功");
            response.put("affectedRows", result);
            response.put("id", entity.getId());
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "MyBatis-Plus插入失败: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    /**
     * 测试MyBatis-Plus查询操作
     */
    @GetMapping("/list")
    public ResponseEntity<Map<String, Object>> testList() {
        Map<String, Object> response = new HashMap<>();

        try {
            List<TestCaseEntity> list = testCaseMapper.selectList(null);

            response.put("success", true);
            response.put("message", "MyBatis-Plus查询成功");
            response.put("data", list);
            response.put("count", list.size());
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "MyBatis-Plus查询失败: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    /**
     * 测试MyBatis-Plus根据ID查询
     */
    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> testGetById(@PathVariable String id) {
        Map<String, Object> response = new HashMap<>();

        try {
            TestCaseEntity entity = testCaseMapper.selectById(id);

            if (entity != null) {
                response.put("success", true);
                response.put("message", "MyBatis-Plus根据ID查询成功");
                response.put("data", entity);
            } else {
                response.put("success", false);
                response.put("message", "未找到指定ID的记录");
            }

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "MyBatis-Plus查询失败: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
}