package com.example.uitest.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.uitest.entity.ParameterizedTestCaseEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 参数化测试用例Mapper接口
 */
@Mapper
public interface ParameterizedTestCaseMapper extends BaseMapper<ParameterizedTestCaseEntity> {
}