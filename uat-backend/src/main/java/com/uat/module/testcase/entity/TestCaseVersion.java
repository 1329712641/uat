package com.uat.module.testcase.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("test_case_version")
public class TestCaseVersion {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long testCaseId;
    private Integer versionNo;
    private String title;
    private String precondition;
    private String steps;
    private String expectedResult;
    private String priority;
    private String status;
    private Long changedBy;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime changedAt;
}
