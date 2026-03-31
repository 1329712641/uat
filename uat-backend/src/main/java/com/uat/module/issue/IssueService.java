package com.uat.module.issue;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.uat.common.PageResult;
import com.uat.common.exception.BizException;
import com.uat.common.util.BeanCopyUtil;
import com.uat.module.issue.dto.AddCommentRequest;
import com.uat.module.issue.dto.AssignIssueRequest;
import com.uat.module.issue.dto.CreateIssueRequest;
import com.uat.module.issue.dto.IssueVO;
import com.uat.module.issue.dto.ReviewIssueRequest;
import com.uat.module.issue.dto.UpdateIssueStatusRequest;
import com.uat.module.issue.entity.Issue;
import com.uat.module.issue.entity.IssueComment;
import com.uat.module.issue.entity.IssueStatusHistory;
import com.uat.module.jira.JiraSyncService;
import com.uat.module.notification.NotificationService;
import com.uat.module.user.UserService;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class IssueService {

    private static final Set<String> REVIEW_DECISIONS = Set.of("BUG", "REQUIREMENT_CHANGE", "REJECTED");
    private static final Set<String> ISSUE_UPDATE_STATUSES = Set.of(
            "WAITING_ASSIGN", "IN_DEV", "WAITING_VERIFY", "WAITING_CLIENT_CONFIRM", "CLOSED");

    private final IssueMapper issueMapper;
    private final IssueCommentMapper issueCommentMapper;
    private final IssueStatusHistoryMapper issueStatusHistoryMapper;
    private final UserService userService;
    private final NotificationService notificationService;
    private final JiraSyncService jiraSyncService;

    @Transactional
    public IssueVO createFeedback(Long projectId, CreateIssueRequest request, Long reporterId) {
        Issue issue = new Issue();
        issue.setProjectId(projectId);
        issue.setIssueType("UNCLASSIFIED");
        issue.setSource("CLIENT_FEEDBACK");
        issue.setTitle(request.getTitle());
        issue.setDescription(request.getDescription());
        issue.setPriority(request.getPriority());
        issue.setStatus("PENDING_REVIEW");
        issue.setModuleName(request.getModuleName());
        issue.setEnvInfo(request.getEnvInfo());
        issue.setTestCaseId(request.getTestCaseId());
        issue.setReporterId(reporterId);
        issueMapper.insert(issue);
        appendHistory(issue.getId(), null, issue.getStatus(), "created", reporterId);
        var reporter = userService.getById(reporterId);
        if (reporter != null) {
            notificationService.notifyIssueCreated(issue, reporter.getEmail());
        }
        return toVO(issue);
    }

    public PageResult<IssueVO> list(Long projectId, int page, int size, Long reporterId) {
        LambdaQueryWrapper<Issue> wrapper = new LambdaQueryWrapper<Issue>()
                .eq(Issue::getProjectId, projectId)
                .eq(reporterId != null, Issue::getReporterId, reporterId)
                .orderByDesc(Issue::getId);
        Page<Issue> entityPage = issueMapper.selectPage(Page.of(page, size), wrapper);
        Page<IssueVO> voPage = Page.of(entityPage.getCurrent(), entityPage.getSize(), entityPage.getTotal());
        voPage.setRecords(entityPage.getRecords().stream().map(this::toVO).toList());
        return PageResult.of(voPage);
    }

    public IssueVO get(Long issueId) {
        return toVO(requireIssue(issueId));
    }

    @Transactional
    public IssueVO review(Long issueId, ReviewIssueRequest request, Long operatorId) {
        Issue issue = requireIssue(issueId);
        if (!"PENDING_REVIEW".equals(issue.getStatus())) {
            throw new BizException("issue is not pending review");
        }
        if (!REVIEW_DECISIONS.contains(request.getDecision())) {
            throw new BizException("invalid review decision");
        }
        String fromStatus = issue.getStatus();
        if ("BUG".equals(request.getDecision())) {
            issue.setIssueType("BUG");
            issue.setStatus("WAITING_REPRODUCE");
        } else if ("REQUIREMENT_CHANGE".equals(request.getDecision())) {
            if (request.getReqChangeDoc() == null || request.getReqChangeDoc().isBlank()) {
                throw new BizException("reqChangeDoc is required for requirement change");
            }
            issue.setIssueType("REQUIREMENT_CHANGE");
            issue.setReqChangeDoc(request.getReqChangeDoc());
            issue.setStatus("PENDING_DECISION");
        } else {
            if (request.getRejectReason() == null || request.getRejectReason().isBlank()) {
                throw new BizException("rejectReason is required for rejected decision");
            }
            issue.setIssueType("REJECTED");
            issue.setRejectReason(request.getRejectReason());
            issue.setStatus("REJECTED");
        }
        issueMapper.updateById(issue);
        appendHistory(issueId, fromStatus, issue.getStatus(), request.getDecision(), operatorId);
        return toVO(issue);
    }

    @Transactional
    public IssueVO assign(Long issueId, AssignIssueRequest request, Long operatorId) {
        Issue issue = requireIssue(issueId);
        if (!Set.of("WAITING_ASSIGN", "PENDING_DECISION").contains(issue.getStatus())) {
            throw new BizException("issue is not ready for assign");
        }
        if (userService.getById(request.getAssigneeId()) == null) {
            throw new BizException("assignee not found");
        }
        String fromStatus = issue.getStatus();
        issue.setAssigneeId(request.getAssigneeId());
        issue.setStatus("IN_DEV");
        issueMapper.updateById(issue);
        appendHistory(issueId, fromStatus, issue.getStatus(), request.getRemark(), operatorId);
        jiraSyncService.syncOnAssign(issue);
        return toVO(issue);
    }

    @Transactional
    public IssueVO updateStatus(Long issueId, UpdateIssueStatusRequest request, Long operatorId) {
        Issue issue = requireIssue(issueId);
        validateStatusUpdate(issue, request);
        String fromStatus = issue.getStatus();
        issue.setStatus(request.getStatus());
        if (request.getFixDescription() != null) {
            issue.setFixDescription(request.getFixDescription());
        }
        if (request.getReproduceSteps() != null) {
            issue.setReproduceSteps(request.getReproduceSteps());
        }
        if (request.getEnvInfo() != null) {
            issue.setEnvInfo(request.getEnvInfo());
        }
        issueMapper.updateById(issue);
        appendHistory(issueId, fromStatus, issue.getStatus(), request.getRemark(), operatorId);
        jiraSyncService.syncOnStatusChange(issue);
        if (issue.getReporterId() != null) {
            var reporter = userService.getById(issue.getReporterId());
            if (reporter != null) {
                notificationService.notifyStatusChanged(issue, reporter.getEmail());
            }
        }
        return toVO(issue);
    }

    private void validateStatusUpdate(Issue issue, UpdateIssueStatusRequest request) {
        String targetStatus = request.getStatus();
        if (!ISSUE_UPDATE_STATUSES.contains(targetStatus)) {
            throw new BizException("invalid issue status");
        }
        String currentStatus = issue.getStatus();
        boolean validTransition = switch (currentStatus) {
            case "WAITING_REPRODUCE" -> "WAITING_ASSIGN".equals(targetStatus);
            case "IN_DEV" -> "WAITING_VERIFY".equals(targetStatus);
            case "WAITING_VERIFY" -> Set.of("WAITING_CLIENT_CONFIRM", "IN_DEV").contains(targetStatus);
            case "WAITING_CLIENT_CONFIRM" -> Set.of("CLOSED", "IN_DEV").contains(targetStatus);
            case "PENDING_DECISION" -> "IN_DEV".equals(targetStatus);
            default -> false;
        };
        if (!validTransition) {
            throw new BizException("invalid status transition");
        }
        if ("WAITING_ASSIGN".equals(targetStatus)
                && (request.getReproduceSteps() == null || request.getReproduceSteps().isBlank())) {
            throw new BizException("reproduceSteps is required");
        }
        if ("WAITING_VERIFY".equals(targetStatus)
                && (request.getFixDescription() == null || request.getFixDescription().isBlank())) {
            throw new BizException("fixDescription is required");
        }
    }

    @Transactional
    public void addComment(Long issueId, AddCommentRequest request, Long operatorId) {
        requireIssue(issueId);
        IssueComment comment = new IssueComment();
        comment.setIssueId(issueId);
        comment.setContent(request.getContent());
        comment.setAuthorId(operatorId);
        issueCommentMapper.insert(comment);
    }

    private Issue requireIssue(Long issueId) {
        Issue issue = issueMapper.selectById(issueId);
        if (issue == null) {
            throw new BizException("issue not found");
        }
        return issue;
    }

    private void appendHistory(Long issueId, String fromStatus, String toStatus, String remark, Long operatorId) {
        IssueStatusHistory history = new IssueStatusHistory();
        history.setIssueId(issueId);
        history.setFromStatus(fromStatus);
        history.setToStatus(toStatus);
        history.setRemark(remark);
        history.setOperatorId(operatorId);
        issueStatusHistoryMapper.insert(history);
    }

    private IssueVO toVO(Issue issue) {
        IssueVO vo = BeanCopyUtil.copy(issue, IssueVO.class);
        var reporter = issue.getReporterId() == null ? null : userService.getById(issue.getReporterId());
        var assignee = issue.getAssigneeId() == null ? null : userService.getById(issue.getAssigneeId());
        vo.setReporterName(reporter == null ? null : reporter.getRealName());
        vo.setAssigneeName(assignee == null ? null : assignee.getRealName());
        vo.setStatusHistory(issueStatusHistoryMapper.selectList(new LambdaQueryWrapper<IssueStatusHistory>()
                        .eq(IssueStatusHistory::getIssueId, issue.getId())
                        .orderByAsc(IssueStatusHistory::getId))
                .stream().map(item -> {
                    IssueVO.IssueStatusHistoryVO historyVO = new IssueVO.IssueStatusHistoryVO();
                    historyVO.setFromStatus(item.getFromStatus());
                    historyVO.setToStatus(item.getToStatus());
                    historyVO.setRemark(item.getRemark());
                    historyVO.setCreatedAt(item.getCreatedAt());
                    var operator = userService.getById(item.getOperatorId());
                    historyVO.setOperatorName(operator == null ? null : operator.getRealName());
                    return historyVO;
                }).toList());
        vo.setComments(issueCommentMapper.selectList(new LambdaQueryWrapper<IssueComment>()
                        .eq(IssueComment::getIssueId, issue.getId())
                        .orderByAsc(IssueComment::getId))
                .stream().map(item -> {
                    IssueVO.IssueCommentVO commentVO = new IssueVO.IssueCommentVO();
                    commentVO.setId(item.getId());
                    commentVO.setContent(item.getContent());
                    commentVO.setCreatedAt(item.getCreatedAt());
                    var author = userService.getById(item.getAuthorId());
                    commentVO.setAuthorName(author == null ? null : author.getRealName());
                    return commentVO;
                }).toList());
        return vo;
    }
}
