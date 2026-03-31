package com.uat.module.jira;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.uat.module.config.entity.JiraConfig;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class JiraClient {

    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public Map<String, String> createIssue(JiraConfig config, String summary, String description) {
        try {
            ObjectNode fields = objectMapper.createObjectNode();
            fields.putObject("project").put("key", config.getJiraProjectKey());
            fields.put("summary", summary);
            fields.putObject("issuetype").put("name", "Bug");
            fields.put("description", description == null ? "" : description);
            ObjectNode body = objectMapper.createObjectNode();
            body.set("fields", fields);
            String response = send(config, "/rest/api/3/issue", "POST", body.toString());
            JsonNode jsonNode = objectMapper.readTree(response);
            return Map.of("key", jsonNode.path("key").asText(), "id", jsonNode.path("id").asText());
        } catch (Exception exception) {
            log.warn("jira create issue failed: {}", exception.getMessage());
            return Map.of();
        }
    }

    public void transitionIssue(JiraConfig config, String issueKey, String targetStatus) {
        log.info("mock jira transition {} -> {}", issueKey, targetStatus);
    }

    public JsonNode searchRecentIssues(JiraConfig config, String updatedAfter) {
        return objectMapper.createArrayNode();
    }

    private String send(JiraConfig config, String path, String method, String body) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(config.getJiraServerUrl() + path))
                .timeout(Duration.ofSeconds(20))
                .header("Authorization", "Basic " + Base64.getEncoder().encodeToString(
                        (config.getUsername() + ":" + config.getApiToken()).getBytes(StandardCharsets.UTF_8)))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json");
        if ("POST".equals(method)) {
            builder.POST(HttpRequest.BodyPublishers.ofString(body));
        } else {
            builder.GET();
        }
        return httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString()).body();
    }
}
