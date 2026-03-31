package com.uat.module.project.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("requirement_doc")
public class RequirementDoc {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long projectId;
    private String fileName;
    private String filePath;
    private Long fileSize;
    private String version;
    private Long uploadedBy;
    private LocalDateTime createdAt;
}
