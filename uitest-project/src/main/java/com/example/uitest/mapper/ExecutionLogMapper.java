package com.example.uitest.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.uitest.entity.ExecutionLogEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 执行日志Mapper接口
 */
@Mapper
public interface ExecutionLogMapper extends BaseMapper<ExecutionLogEntity> {
}