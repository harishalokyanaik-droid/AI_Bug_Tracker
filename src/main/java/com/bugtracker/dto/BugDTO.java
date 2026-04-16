package com.bugtracker.dto;

import com.bugtracker.model.Bug;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BugDTO {

    private Long id;

    @NotBlank(message = "Title is required")
    private String title;

    @NotBlank(message = "Description is required")
    private String description;

    @NotNull(message = "Priority is required")
    private Bug.Priority priority;

    private Bug.Status status;

    private Long developerId;
    private String developerName;
    private String developerEmail;

    private String jiraTicketId;
    private String jiraTicketUrl;
    private String aiSuggestion;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static BugDTO fromBug(Bug bug) {
        BugDTOBuilder builder = BugDTO.builder()
                .id(bug.getId())
                .title(bug.getTitle())
                .description(bug.getDescription())
                .priority(bug.getPriority())
                .status(bug.getStatus())
                .jiraTicketId(bug.getJiraTicketId())
                .jiraTicketUrl(bug.getJiraTicketUrl())
                .aiSuggestion(bug.getAiSuggestion())
                .createdAt(bug.getCreatedAt())
                .updatedAt(bug.getUpdatedAt());

        if (bug.getAssignedDeveloper() != null) {
            builder.developerId(bug.getAssignedDeveloper().getId())
                   .developerName(bug.getAssignedDeveloper().getName())
                   .developerEmail(bug.getAssignedDeveloper().getEmail());
        }
        return builder.build();
    }
}
