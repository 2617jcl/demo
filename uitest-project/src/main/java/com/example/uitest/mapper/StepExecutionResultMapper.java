package com.example.uitest.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.uitest.entity.StepExecutionResultEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 统一的步骤执行结果Mapper接口
 */
@Mapper
public interface StepExecutionResultMapper extends BaseMapper<StepExecutionResultEntity> {
}