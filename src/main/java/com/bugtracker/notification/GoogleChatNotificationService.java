package com.bugtracker.notification;

import com.bugtracker.model.Bug;
import com.bugtracker.model.Developer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class GoogleChatNotificationService {

    @Value("${google.chat.webhook-url}")
    private String webhookUrl;

    private final RestTemplate restTemplate;

    @Async
    public void sendBugAssignmentNotification(Bug bug, Developer developer) {
        log.info("Sending Google Chat notification for bug: {}", bug.getTitle());

        String priorityEmoji = switch (bug.getPriority()) {
            case CRITICAL -> "🔴";
            case HIGH -> "🟠";
            case MEDIUM -> "🟡";
            case LOW -> "🟢";
        };

        String message = buildFormattedMessage(bug, developer, priorityEmoji);
        sendMessage(message);
    }

    @Async
    public void sendStatusUpdateNotification(Bug bug, String oldStatus, String newStatus) {
        log.info("Sending Google Chat status update for bug: {}", bug.getTitle());

        String text = String.format(
                "📋 *Bug Status Updated*\n" +
                "Bug: *%s*\n" +
                "Status: %s → *%s*\n" +
                "Jira Ticket: `%s`",
                bug.getTitle(),
                oldStatus,
                newStatus,
                bug.getJiraTicketId() != null ? bug.getJiraTicketId() : "N/A"
        );
        sendMessage(text);
    }

    @Async
    public void sendNewBugNotification(Bug bug) {
        log.info("Sending Google Chat new bug notification: {}", bug.getTitle());

        String text = String.format(
                "🐛 *New Bug Created*\n" +
                "Title: *%s*\n" +
                "Priority: %s\n" +
                "Jira Ticket: `%s`\n" +
                "Status: %s",
                bug.getTitle(),
                bug.getPriority().name(),
                bug.getJiraTicketId() != null ? bug.getJiraTicketId() : "Pending",
                bug.getStatus().name()
        );
        sendMessage(text);
    }

    private String buildFormattedMessage(Bug bug, Developer developer, String priorityEmoji) {
        return String.format(
                "🐛 *New Bug Assigned*\n\n" +
                "📌 *Bug Title:* %s\n" +
                "👤 *Assigned to:* %s\n" +
                "📧 *Developer Email:* %s\n" +
                "🎫 *Jira Ticket:* `%s`\n" +
                "%s *Priority:* %s\n" +
                "📊 *Status:* %s\n\n" +
                "%s",
                bug.getTitle(),
                developer.getName(),
                developer.getEmail(),
                bug.getJiraTicketId() != null ? bug.getJiraTicketId() : "N/A",
                priorityEmoji,
                bug.getPriority().name(),
                bug.getStatus().name(),
                bug.getJiraTicketUrl() != null ? "🔗 " + bug.getJiraTicketUrl() : ""
        );
    }

    private void sendMessage(String text) {
        if (webhookUrl == null || webhookUrl.contains("YOUR_SPACE")) {
            log.warn("Google Chat webhook not configured, skipping notification. Message: {}", text);
            return;
        }

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            Map<String, String> body = new HashMap<>();
            body.put("text", text);

            HttpEntity<Map<String, String>> request = new HttpEntity<>(body, headers);
            ResponseEntity<String> response = restTemplate.postForEntity(webhookUrl, request, String.class);

            if (response.getStatusCode().is2xxSuccessful()) {
                log.info("Google Chat notification sent successfully");
            } else {
                log.warn("Google Chat webhook returned status: {}", response.getStatusCode());
            }
        } catch (Exception e) {
            log.error("Failed to send Google Chat notification: {}", e.getMessage(), e);
        }
    }
}
