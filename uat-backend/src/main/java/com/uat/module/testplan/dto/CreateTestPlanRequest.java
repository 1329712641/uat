package com.uat.module.testplan.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.time.LocalDate;
import java.util.List;
import lombok.Data;

@Data
public class CreateTestPlanRequest {

    @NotBlank
    private String name;
    private String description;
    private Long assigneeId;
    private LocalDate startDate;
    private LocalDate endDate;
    @NotEmpty
    private List<Long> testCaseIds;
}
