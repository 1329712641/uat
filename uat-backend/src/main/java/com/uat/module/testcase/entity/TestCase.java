package com.uat.module.testcase.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.uat.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@TableName("test_case")
@EqualsAndHashCode(callSuper = true)
public class TestCase extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long projectId;
    private String moduleName;
    private String title;
    private String precondition;
    private String steps;
    private String expectedResult;
    private String priority;
    private String status;
    private String reqDocRef;
    private Long createdBy;
    private Long updatedBy;
    @TableLogic
    private Integer deleted;
}
