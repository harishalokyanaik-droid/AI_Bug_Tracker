package com.bugtracker.dto;

import com.bugtracker.model.Developer;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeveloperDTO {

    private Long id;

    @NotBlank(message = "Name is required")
    private String name;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    private String email;

    private String team;
    private String jiraAccountId;
    private long bugCount;

    public static DeveloperDTO fromDeveloper(Developer developer) {
        return DeveloperDTO.builder()
                .id(developer.getId())
                .name(developer.getName())
                .email(developer.getEmail())
                .team(developer.getTeam())
                .jiraAccountId(developer.getJiraAccountId())
                .build();
    }
}
