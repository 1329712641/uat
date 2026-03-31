package com.uat.module.file;

import com.uat.common.Result;
import com.uat.module.project.entity.RequirementDoc;
import com.uat.security.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/projects/{projectId}/files")
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;

    @PostMapping("/requirement-docs")
    public Result<RequirementDoc> uploadRequirementDoc(@PathVariable Long projectId,
                                                       @RequestParam(required = false) String version,
                                                       @RequestParam("file") MultipartFile file) throws Exception {
        return Result.ok(fileService.uploadRequirementDoc(projectId, SecurityUtil.currentUser().userId(), version, file));
    }
}
