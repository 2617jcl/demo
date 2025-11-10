package com.example.uitest.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.uitest.entity.ExecutionResultEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 执行结果Mapper接口
 */
@Mapper
public interface ExecutionResultMapper extends BaseMapper<ExecutionResultEntity> {
}