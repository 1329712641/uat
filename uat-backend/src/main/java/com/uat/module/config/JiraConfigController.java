package com.uat.module.config;

import com.uat.common.Result;
import com.uat.module.config.entity.JiraConfig;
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
@RequestMapping("/api/projects/{projectId}/jira-config")
@RequiredArgsConstructor
public class JiraConfigController {

    private final JiraConfigService jiraConfigService;

    @GetMapping
    public Result<JiraConfig> get(@PathVariable Long projectId) {
        JiraConfig config = jiraConfigService.getByProjectId(projectId);
        if (config != null && config.getApiToken() != null && config.getApiToken().length() > 4) {
            config.setApiToken("****" + config.getApiToken().substring(config.getApiToken().length() - 4));
        }
        return Result.ok(config);
    }

    @PostMapping
    public Result<JiraConfig> save(@PathVariable Long projectId, @RequestBody JiraConfig request) {
        return Result.ok(jiraConfigService.saveOrUpdate(projectId, request));
    }

    @PutMapping("/toggle")
    public Result<?> toggle(@PathVariable Long projectId, @RequestParam boolean enabled) {
        jiraConfigService.toggleEnabled(projectId, enabled);
        return Result.ok();
    }
}
