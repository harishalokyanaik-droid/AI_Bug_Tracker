package com.bugtracker.notification;

import com.bugtracker.model.Bug;
import com.bugtracker.model.Developer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import jakarta.mail.internet.MimeMessage;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailNotificationService {

    private final JavaMailSender mailSender;

    @Async
    public void sendBugAssignmentEmail(Bug bug, Developer developer) {
        log.info("Sending assignment email to: {}", developer.getEmail());

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setTo(developer.getEmail());
            helper.setSubject("🐛 New Bug Assigned: " + bug.getTitle());
            helper.setText(buildEmailBody(bug, developer), true);

            mailSender.send(message);
            log.info("Email sent successfully to {}", developer.getEmail());

        } catch (Exception e) {
            log.error("Failed to send email to {}: {}", developer.getEmail(), e.getMessage(), e);
        }
    }

    @Async
    public void sendStatusUpdateEmail(Bug bug, String newStatus) {
        if (bug.getAssignedDeveloper() == null) return;
        Developer developer = bug.getAssignedDeveloper();
        log.info("Sending status update email to: {}", developer.getEmail());

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setTo(developer.getEmail());
            helper.setSubject("📋 Bug Status Updated: " + bug.getTitle());
            helper.setText(buildStatusUpdateEmailBody(bug, newStatus), true);

            mailSender.send(message);
        } catch (Exception e) {
            log.error("Failed to send status update email: {}", e.getMessage(), e);
        }
    }

    private String buildEmailBody(Bug bug, Developer developer) {
        return """
                <!DOCTYPE html>
                <html>
                <head>
                    <style>
                        body { font-family: Arial, sans-serif; background-color: #f4f4f4; margin: 0; padding: 20px; }
                        .container { background-color: #ffffff; border-radius: 8px; padding: 30px; max-width: 600px; margin: 0 auto; box-shadow: 0 2px 10px rgba(0,0,0,0.1); }
                        .header { background: linear-gradient(135deg, #667eea 0%%, #764ba2 100%%); color: white; padding: 20px; border-radius: 6px 6px 0 0; text-align: center; }
                        .header h1 { margin: 0; font-size: 24px; }
                        .content { padding: 20px 0; }
                        .field { margin-bottom: 15px; }
                        .label { font-weight: bold; color: #555; font-size: 12px; text-transform: uppercase; letter-spacing: 1px; }
                        .value { color: #333; font-size: 15px; margin-top: 4px; }
                        .badge { display: inline-block; padding: 4px 12px; border-radius: 20px; font-size: 12px; font-weight: bold; }
                        .priority-critical { background: #fee2e2; color: #dc2626; }
                        .priority-high { background: #fef3c7; color: #d97706; }
                        .priority-medium { background: #dbeafe; color: #2563eb; }
                        .priority-low { background: #d1fae5; color: #059669; }
                        .jira-link { background: #0052cc; color: white; padding: 10px 20px; border-radius: 5px; text-decoration: none; display: inline-block; margin-top: 15px; }
                        .footer { text-align: center; color: #999; font-size: 12px; margin-top: 20px; border-top: 1px solid #eee; padding-top: 15px; }
                    </style>
                </head>
                <body>
                    <div class="container">
                        <div class="header">
                            <h1>🐛 Bug Assigned to You</h1>
                        </div>
                        <div class="content">
                            <p>Hi <strong>%s</strong>,</p>
                            <p>A new bug has been assigned to you. Please review the details below:</p>
                            
                            <div class="field">
                                <div class="label">Bug Title</div>
                                <div class="value"><strong>%s</strong></div>
                            </div>
                            
                            <div class="field">
                                <div class="label">Description</div>
                                <div class="value">%s</div>
                            </div>
                            
                            <div class="field">
                                <div class="label">Priority</div>
                                <div class="value">
                                    <span class="badge priority-%s">%s</span>
                                </div>
                            </div>
                            
                            <div class="field">
                                <div class="label">Status</div>
                                <div class="value">%s</div>
                            </div>
                            
                            <div class="field">
                                <div class="label">Jira Ticket ID</div>
                                <div class="value"><strong>%s</strong></div>
                            </div>
                            
                            %s
                            
                            <p style="margin-top: 20px; color: #666;">Please login to the Bug Tracker dashboard to take action on this bug.</p>
                        </div>
                        <div class="footer">
                            <p>Bug Tracking System | Automated Notification</p>
                        </div>
                    </div>
                </body>
                </html>
                """.formatted(
                developer.getName(),
                bug.getTitle(),
                bug.getDescription(),
                bug.getPriority().name().toLowerCase(),
                bug.getPriority().name(),
                bug.getStatus().name(),
                bug.getJiraTicketId() != null ? bug.getJiraTicketId() : "Not assigned",
                bug.getJiraTicketUrl() != null
                        ? "<a href='" + bug.getJiraTicketUrl() + "' class='jira-link'>View in Jira →</a>"
                        : ""
        );
    }

    private String buildStatusUpdateEmailBody(Bug bug, String newStatus) {
        Developer developer = bug.getAssignedDeveloper();
        return """
                <!DOCTYPE html>
                <html>
                <body style="font-family: Arial, sans-serif; padding: 20px;">
                    <h2>Bug Status Update</h2>
                    <p>Hi <strong>%s</strong>,</p>
                    <p>The status of a bug assigned to you has been updated.</p>
                    <table style="border-collapse: collapse; width: 100%%;">
                        <tr><td style="padding: 8px; border: 1px solid #ddd;"><strong>Bug</strong></td><td style="padding: 8px; border: 1px solid #ddd;">%s</td></tr>
                        <tr><td style="padding: 8px; border: 1px solid #ddd;"><strong>New Status</strong></td><td style="padding: 8px; border: 1px solid #ddd;">%s</td></tr>
                        <tr><td style="padding: 8px; border: 1px solid #ddd;"><strong>Jira Ticket</strong></td><td style="padding: 8px; border: 1px solid #ddd;">%s</td></tr>
                    </table>
                </body>
                </html>
                """.formatted(
                developer.getName(),
                bug.getTitle(),
                newStatus,
                bug.getJiraTicketId() != null ? bug.getJiraTicketId() : "N/A"
        );
    }
}
