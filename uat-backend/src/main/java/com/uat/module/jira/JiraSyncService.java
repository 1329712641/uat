package com.uat.module.jira;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.uat.module.config.JiraConfigService;
import com.uat.module.config.entity.JiraConfig;
import com.uat.module.issue.IssueMapper;
import com.uat.module.issue.entity.Issue;
import com.uat.module.jira.entity.JiraMapping;
import java.time.LocalDateTime;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class JiraSyncService {

    private final JiraConfigService jiraConfigService;
    private final JiraClient jiraClient;
    private final JiraMappingMapper jiraMappingMapper;
    private final IssueMapper issueMapper;

    public void syncOnAssign(Issue issue) {
        JiraConfig config = jiraConfigService.getByProjectId(issue.getProjectId());
        if (config == null || config.getEnabled() == null || config.getEnabled() != 1) {
            return;
        }
        JiraMapping mapping = jiraMappingMapper.selectOne(new LambdaQueryWrapper<JiraMapping>()
                .eq(JiraMapping::getIssueId, issue.getId()));
        if (mapping == null) {
            Map<String, String> created = jiraClient.createIssue(config, issue.getTitle(), issue.getDescription());
            if (!created.isEmpty()) {
                JiraMapping newMapping = new JiraMapping();
                newMapping.setIssueId(issue.getId());
                newMapping.setJiraIssueKey(created.get("key"));
                newMapping.setJiraIssueId(created.get("id"));
                newMapping.setLastSyncedAt(LocalDateTime.now());
                jiraMappingMapper.insert(newMapping);
                issue.setJiraIssueKey(created.get("key"));
                issueMapper.updateById(issue);
            }
            return;
        }
        jiraClient.transitionIssue(config, mapping.getJiraIssueKey(), "In Progress");
        mapping.setLastSyncedAt(LocalDateTime.now());
        jiraMappingMapper.updateById(mapping);
    }

    public void syncOnStatusChange(Issue issue) {
        JiraConfig config = jiraConfigService.getByProjectId(issue.getProjectId());
        if (config == null || config.getEnabled() == null || config.getEnabled() != 1) {
            return;
        }
        JiraMapping mapping = jiraMappingMapper.selectOne(new LambdaQueryWrapper<JiraMapping>()
                .eq(JiraMapping::getIssueId, issue.getId()));
        if (mapping == null) {
            return;
        }
        jiraClient.transitionIssue(config, mapping.getJiraIssueKey(), issue.getStatus());
        mapping.setLastSyncedAt(LocalDateTime.now());
        jiraMappingMapper.updateById(mapping);
    }
}
