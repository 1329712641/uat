package com.uat.module.testcase.dto;

import java.util.List;
import lombok.Data;

@Data
public class BatchImportRequest {

    private List<CreateTestCaseRequest> cases;
}
