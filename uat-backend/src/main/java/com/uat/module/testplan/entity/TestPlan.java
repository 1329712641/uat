package com.uat.module.testplan.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.uat.common.BaseEntity;
import java.time.LocalDate;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@TableName("test_plan")
@EqualsAndHashCode(callSuper = true)
public class TestPlan extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long projectId;
    private String name;
    private String description;
    private Long assigneeId;
    private String status;
    private LocalDate startDate;
    private LocalDate endDate;
    private Long createdBy;
    @TableLogic
    private Integer deleted;
}
