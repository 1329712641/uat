package com.uat.module.issue;

import com.uat.common.PageResult;
import com.uat.common.Result;
import com.uat.module.issue.dto.AddCommentRequest;
import com.uat.module.issue.dto.AssignIssueRequest;
import com.uat.module.issue.dto.CreateIssueRequest;
import com.uat.module.issue.dto.IssueVO;
import com.uat.module.issue.dto.ReviewIssueRequest;
import com.uat.module.issue.dto.UpdateIssueStatusRequest;
import com.uat.security.SecurityUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/projects/{projectId}/issues")
@RequiredArgsConstructor
public class IssueController {

    private final IssueService issueService;

    @PostMapping("/feedback")
    public Result<IssueVO> createFeedback(@PathVariable Long projectId, @Valid @RequestBody CreateIssueRequest request) {
        return Result.ok(issueService.createFeedback(projectId, request, SecurityUtil.currentUser().userId()));
    }

    @GetMapping
    public Result<PageResult<IssueVO>> list(@PathVariable Long projectId,
                                            @RequestParam(defaultValue = "1") int page,
                                            @RequestParam(defaultValue = "20") int size,
                                            @RequestParam(required = false) Boolean mine) {
        Long reporterId = Boolean.TRUE.equals(mine) ? SecurityUtil.currentUser().userId() : null;
        return Result.ok(issueService.list(projectId, page, size, reporterId));
    }

    @GetMapping("/{issueId}")
    public Result<IssueVO> get(@PathVariable Long issueId) {
        return Result.ok(issueService.get(issueId));
    }

    @PostMapping("/{issueId}/review")
    public Result<IssueVO> review(@PathVariable Long issueId, @Valid @RequestBody ReviewIssueRequest request) {
        return Result.ok(issueService.review(issueId, request, SecurityUtil.currentUser().userId()));
    }

    @PostMapping("/{issueId}/assign")
    public Result<IssueVO> assign(@PathVariable Long issueId, @Valid @RequestBody AssignIssueRequest request) {
        return Result.ok(issueService.assign(issueId, request, SecurityUtil.currentUser().userId()));
    }

    @PutMapping("/{issueId}/status")
    public Result<IssueVO> updateStatus(@PathVariable Long issueId, @Valid @RequestBody UpdateIssueStatusRequest request) {
        return Result.ok(issueService.updateStatus(issueId, request, SecurityUtil.currentUser().userId()));
    }

    @PostMapping("/{issueId}/comments")
    public Result<?> addComment(@PathVariable Long issueId, @Valid @RequestBody AddCommentRequest request) {
        issueService.addComment(issueId, request, SecurityUtil.currentUser().userId());
        return Result.ok();
    }
}
