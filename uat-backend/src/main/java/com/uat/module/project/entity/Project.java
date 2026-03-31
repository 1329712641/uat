package com.uat.module.project.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.uat.common.BaseEntity;
import java.time.LocalDate;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@TableName("project")
@EqualsAndHashCode(callSuper = true)
public class Project extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private String version;
    private String clientName;
    private String description;
    private String status;
    private LocalDate startDate;
    private LocalDate endDate;
    private Long createdBy;
    @TableLogic
    private Integer deleted;
}
