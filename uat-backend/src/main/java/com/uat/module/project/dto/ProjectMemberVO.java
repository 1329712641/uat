package com.uat.module.project.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ProjectMemberVO {

    private Long userId;
    private String username;
    private String realName;
    private String email;
    private String projectRole;
}
