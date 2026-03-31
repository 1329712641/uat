package com.uat.module.project;

import com.uat.common.PageResult;
import com.uat.common.Result;
import com.uat.module.project.dto.CreateProjectRequest;
import com.uat.module.project.dto.ProjectMemberRequest;
import com.uat.module.project.dto.ProjectMemberVO;
import com.uat.module.project.dto.ProjectVO;
import com.uat.security.SecurityUtil;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
public class ProjectController {

    private final ProjectService projectService;

    @PostMapping
    public Result<ProjectVO> create(@Valid @RequestBody CreateProjectRequest request) {
        return Result.ok(projectService.create(request, SecurityUtil.currentUser().userId()));
    }

    @GetMapping
    public Result<PageResult<ProjectVO>> list(@RequestParam(defaultValue = "1") int page,
                                              @RequestParam(defaultValue = "20") int size) {
        return Result.ok(projectService.list(page, size));
    }

    @GetMapping("/{id}")
    public Result<ProjectVO> get(@PathVariable Long id) {
        return Result.ok(projectService.get(id));
    }

    @PutMapping("/{id}/status")
    public Result<?> updateStatus(@PathVariable Long id, @RequestParam String status) {
        projectService.updateStatus(id, status);
        return Result.ok();
    }

    @PostMapping("/{id}/members")
    public Result<?> addMember(@PathVariable Long id, @Valid @RequestBody ProjectMemberRequest request) {
        projectService.addMember(id, request);
        return Result.ok();
    }

    @GetMapping("/{id}/members")
    public Result<List<ProjectMemberVO>> listMembers(@PathVariable Long id) {
        return Result.ok(projectService.listMembers(id));
    }

    @DeleteMapping("/{id}/members/{userId}")
    public Result<?> removeMember(@PathVariable Long id, @PathVariable Long userId) {
        projectService.removeMember(id, userId);
        return Result.ok();
    }
}
