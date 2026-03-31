package com.uat.module.notification;

import com.uat.module.issue.entity.Issue;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final JavaMailSender mailSender;

    @Async("mailExecutor")
    public void notifyIssueCreated(Issue issue, String email) {
        sendMail(email, "[UAT] New Issue: " + issue.getTitle(), issue.getDescription());
    }

    @Async("mailExecutor")
    public void notifyStatusChanged(Issue issue, String email) {
        sendMail(email, "[UAT] Issue Updated: " + issue.getTitle(), issue.getStatus());
    }

    private void sendMail(String email, String subject, String content) {
        if (email == null || email.isBlank()) {
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(email);
            message.setSubject(subject);
            message.setText(content == null ? "" : content);
            mailSender.send(message);
        } catch (Exception exception) {
            log.warn("send mail failed: {}", exception.getMessage());
        }
    }
}
