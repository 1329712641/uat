package com.uat.module.issue.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("issue_attachment")
public class IssueAttachment {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long issueId;
    private String fileName;
    private String filePath;
    private Long uploadedBy;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
