package com.uat.module.testplan;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.uat.module.testplan.entity.TestExecution;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface TestExecutionMapper extends BaseMapper<TestExecution> {
}
