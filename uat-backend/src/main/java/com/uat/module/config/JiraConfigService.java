package com.uat.module.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.uat.common.exception.BizException;
import com.uat.module.config.entity.JiraConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class JiraConfigService {

    private final JiraConfigMapper jiraConfigMapper;

    public JiraConfig getByProjectId(Long projectId) {
        return jiraConfigMapper.selectOne(new LambdaQueryWrapper<JiraConfig>().eq(JiraConfig::getProjectId, projectId));
    }

    public JiraConfig saveOrUpdate(Long projectId, JiraConfig request) {
        JiraConfig existing = getByProjectId(projectId);
        if (existing == null) {
            request.setProjectId(projectId);
            if (request.getEnabled() == null) {
                request.setEnabled(1);
            }
            if (request.getSyncInterval() == null) {
                request.setSyncInterval(5);
            }
            jiraConfigMapper.insert(request);
            return request;
        }
        existing.setJiraServerUrl(request.getJiraServerUrl());
        existing.setJiraProjectKey(request.getJiraProjectKey());
        existing.setApiToken(request.getApiToken());
        existing.setUsername(request.getUsername());
        existing.setEnabled(request.getEnabled() == null ? existing.getEnabled() : request.getEnabled());
        existing.setSyncInterval(request.getSyncInterval() == null ? existing.getSyncInterval() : request.getSyncInterval());
        jiraConfigMapper.updateById(existing);
        return existing;
    }

    public void toggleEnabled(Long projectId, boolean enabled) {
        JiraConfig config = getByProjectId(projectId);
        if (config == null) {
            throw new BizException("jira config not found");
        }
        config.setEnabled(enabled ? 1 : 0);
        jiraConfigMapper.updateById(config);
    }
}
