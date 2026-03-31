package com.uat.module.project.dto;

import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;
import lombok.Data;

@Data
public class CreateProjectRequest {

    @NotBlank
    private String name;

    private String version;
    private String clientName;
    private String description;
    private LocalDate startDate;
    private LocalDate endDate;
}
