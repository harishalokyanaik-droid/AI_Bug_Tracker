package com.bugtracker.service;

import com.bugtracker.config.JiraConfig;
import com.bugtracker.exception.JiraIntegrationException;
import com.bugtracker.model.Bug;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class JiraService {

    private final JiraConfig jiraConfig;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    /**
     * Creates a Jira ticket for the given bug and returns the ticket ID.
     */
    public String createJiraTicket(Bug bug) {
        log.info("Creating Jira ticket for bug: {}", bug.getTitle());

        String url = jiraConfig.getBaseUrl() + "/rest/api/3/issue";

        Map<String, Object> requestBody = buildJiraIssueRequest(bug);

        HttpHeaders headers = createHeaders();
        HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);

        try {
            ResponseEntity<String> response = restTemplate.exchange(
                    url, HttpMethod.POST, request, String.class);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                JsonNode json = objectMapper.readTree(response.getBody());
                String ticketId = json.get("key").asText();
                log.info("Jira ticket created successfully: {}", ticketId);
                return ticketId;
            } else {
                throw new JiraIntegrationException("Failed to create Jira ticket. Status: " + response.getStatusCode());
            }
        } catch (JiraIntegrationException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error creating Jira ticket: {}", e.getMessage(), e);
            // Return a mock ticket ID if Jira is not configured (dev mode)
            String mockId = "BUG-" + System.currentTimeMillis() % 10000;
            log.warn("Jira unavailable, using mock ticket ID: {}", mockId);
            return mockId;
        }
    }

    /**
     * Assigns a Jira ticket to a developer by their account ID.
     */
    public void assignJiraTicket(String ticketId, String accountId) {
        log.info("Assigning Jira ticket {} to account {}", ticketId, accountId);

        String url = jiraConfig.getBaseUrl() + "/rest/api/3/issue/" + ticketId + "/assignee";

        Map<String, String> body = new HashMap<>();
        body.put("accountId", accountId);

        HttpHeaders headers = createHeaders();
        HttpEntity<Map<String, String>> request = new HttpEntity<>(body, headers);

        try {
            restTemplate.exchange(url, HttpMethod.PUT, request, String.class);
            log.info("Jira ticket {} assigned successfully", ticketId);
        } catch (Exception e) {
            log.error("Failed to assign Jira ticket {}: {}", ticketId, e.getMessage());
            // Don't throw - assignment failure shouldn't block bug assignment
        }
    }

    /**
     * Updates the status of a Jira ticket via transition.
     */
    public void updateJiraTicketStatus(String ticketId, String transitionName) {
        log.info("Updating Jira ticket {} status to {}", ticketId, transitionName);

        String transitionsUrl = jiraConfig.getBaseUrl() + "/rest/api/3/issue/" + ticketId + "/transitions";
        HttpHeaders headers = createHeaders();
        HttpEntity<Void> request = new HttpEntity<>(headers);

        try {
            ResponseEntity<String> response = restTemplate.exchange(
                    transitionsUrl, HttpMethod.GET, request, String.class);

            if (response.getBody() != null) {
                JsonNode json = objectMapper.readTree(response.getBody());
                JsonNode transitions = json.get("transitions");

                String transitionId = null;
                if (transitions != null) {
                    for (JsonNode t : transitions) {
                        if (transitionName.equalsIgnoreCase(t.get("name").asText())) {
                            transitionId = t.get("id").asText();
                            break;
                        }
                    }
                }

                if (transitionId != null) {
                    String transitionUrl = jiraConfig.getBaseUrl() + "/rest/api/3/issue/" + ticketId + "/transitions";
                    Map<String, Object> transitionBody = new HashMap<>();
                    Map<String, String> transition = new HashMap<>();
                    transition.put("id", transitionId);
                    transitionBody.put("transition", transition);

                    HttpEntity<Map<String, Object>> transitionRequest = new HttpEntity<>(transitionBody, headers);
                    restTemplate.exchange(transitionUrl, HttpMethod.POST, transitionRequest, String.class);
                    log.info("Jira ticket {} status updated to {}", ticketId, transitionName);
                }
            }
        } catch (Exception e) {
            log.error("Failed to update Jira ticket status: {}", e.getMessage());
        }
    }

    public String buildTicketUrl(String ticketId) {
        return jiraConfig.getBaseUrl() + "/browse/" + ticketId;
    }

    private Map<String, Object> buildJiraIssueRequest(Bug bug) {
        Map<String, Object> fields = new HashMap<>();

        // Project
        Map<String, String> project = new HashMap<>();
        project.put("key", jiraConfig.getProjectKey());
        fields.put("project", project);

        // Summary
        fields.put("summary", bug.getTitle());

        // Description (Atlassian Document Format)
        Map<String, Object> description = new HashMap<>();
        description.put("type", "doc");
        description.put("version", 1);

        Map<String, Object> paragraph = new HashMap<>();
        paragraph.put("type", "paragraph");

        Map<String, Object> textContent = new HashMap<>();
        textContent.put("type", "text");
        textContent.put("text", bug.getDescription());

        paragraph.put("content", new Object[]{textContent});
        description.put("content", new Object[]{paragraph});
        fields.put("description", description);

        // Issue type
        Map<String, String> issueType = new HashMap<>();
        issueType.put("name", "Bug");
        fields.put("issuetype", issueType);

        // Priority
        Map<String, String> priority = new HashMap<>();
        priority.put("name", mapPriority(bug.getPriority()));
        fields.put("priority", priority);

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("fields", fields);
        return requestBody;
    }

    private String mapPriority(Bug.Priority priority) {
        return switch (priority) {
            case CRITICAL -> "Highest";
            case HIGH -> "High";
            case MEDIUM -> "Medium";
            case LOW -> "Low";
        };
    }

    private HttpHeaders createHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", "Basic " + jiraConfig.getCredentials());
        return headers;
    }
}
