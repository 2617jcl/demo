package com.example.uitest.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.uitest.entity.TestCaseEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 测试用例Mapper接口
 */
@Mapper
public interface TestCaseMapper extends BaseMapper<TestCaseEntity> {
}