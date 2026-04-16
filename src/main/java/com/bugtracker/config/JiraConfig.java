package com.bugtracker.config;

import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
@Data
public class JiraConfig {

    @Value("${jira.base-url}")
    private String baseUrl;

    @Value("${jira.username}")
    private String username;

    @Value("${jira.api-token}")
    private String apiToken;

    @Value("${jira.project-key}")
    private String projectKey;

    public String getCredentials() {
        return java.util.Base64.getEncoder()
                .encodeToString((username + ":" + apiToken).getBytes());
    }
}
