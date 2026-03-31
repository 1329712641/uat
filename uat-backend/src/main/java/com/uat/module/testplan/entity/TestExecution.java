package com.uat.module.testplan.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.uat.common.BaseEntity;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@TableName("test_execution")
@EqualsAndHashCode(callSuper = true)
public class TestExecution extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long testPlanId;
    private Long testCaseId;
    private String result;
    private String remark;
    private String attachmentPath;
    private Long issueId;
    private Long executedBy;
    private LocalDateTime executedAt;
}
