package com.example.uitest.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.uitest.entity.TestDatasetsEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 测试数据集Mapper接口
 */
@Mapper
public interface TestDatasetsMapper extends BaseMapper<TestDatasetsEntity> {
}