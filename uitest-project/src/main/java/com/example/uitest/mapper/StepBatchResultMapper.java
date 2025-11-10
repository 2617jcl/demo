package com.example.uitest.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.uitest.entity.StepBatchResultEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 步骤批量执行结果Mapper接口
 */
@Mapper
public interface StepBatchResultMapper extends BaseMapper<StepBatchResultEntity> {
}