package com.uat.module.issue;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.uat.module.issue.entity.Issue;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface IssueMapper extends BaseMapper<Issue> {
}
