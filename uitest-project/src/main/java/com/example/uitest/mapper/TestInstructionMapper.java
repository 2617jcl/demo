package com.example.uitest.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.uitest.entity.TestInstructionEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 测试指令Mapper接口
 */
@Mapper
public interface TestInstructionMapper extends BaseMapper<TestInstructionEntity> {
}