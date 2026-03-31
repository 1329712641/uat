package com.uat.module.issue;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.uat.module.issue.entity.IssueStatusHistory;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface IssueStatusHistoryMapper extends BaseMapper<IssueStatusHistory> {
}
