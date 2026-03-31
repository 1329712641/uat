package com.uat.module.project.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ProjectMemberRequest {

    @NotNull
    private Long userId;

    @NotBlank
    private String projectRole;
}
