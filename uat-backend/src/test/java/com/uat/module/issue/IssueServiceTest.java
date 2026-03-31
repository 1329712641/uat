package com.uat.module.issue;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.uat.common.exception.BizException;
import com.uat.module.issue.dto.ReviewIssueRequest;
import com.uat.module.issue.dto.UpdateIssueStatusRequest;
import com.uat.module.issue.entity.Issue;
import com.uat.module.jira.JiraSyncService;
import com.uat.module.notification.NotificationService;
import com.uat.module.user.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class IssueServiceTest {

    @Mock
    private IssueMapper issueMapper;
    @Mock
    private IssueCommentMapper issueCommentMapper;
    @Mock
    private IssueStatusHistoryMapper issueStatusHistoryMapper;
    @Mock
    private UserService userService;
    @Mock
    private NotificationService notificationService;
    @Mock
    private JiraSyncService jiraSyncService;

    @InjectMocks
    private IssueService issueService;

    @Test
    void review_should_reject_requirement_change_without_doc() {
        Issue issue = new Issue();
        issue.setId(1L);
        issue.setStatus("PENDING_REVIEW");
        when(issueMapper.selectById(1L)).thenReturn(issue);

        ReviewIssueRequest request = new ReviewIssueRequest();
        request.setDecision("REQUIREMENT_CHANGE");

        assertThrows(BizException.class, () -> issueService.review(1L, request, 99L));
        verify(issueMapper, never()).updateById(any());
    }

    @Test
    void updateStatus_should_reject_invalid_transition() {
        Issue issue = new Issue();
        issue.setId(1L);
        issue.setStatus("WAITING_REPRODUCE");
        when(issueMapper.selectById(1L)).thenReturn(issue);

        UpdateIssueStatusRequest request = new UpdateIssueStatusRequest();
        request.setStatus("WAITING_VERIFY");

        assertThrows(BizException.class, () -> issueService.updateStatus(1L, request, 99L));
        verify(issueMapper, never()).updateById(any());
    }
}
