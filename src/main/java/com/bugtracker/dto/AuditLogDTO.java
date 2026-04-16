package com.bugtracker.dto;

import com.bugtracker.model.AuditLog;
import lombok.*;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLogDTO {

    private Long   id;
    private Long   bugId;
    private String bugTitle;
    private String action;
    private String performedBy;
    private String oldValue;
    private String newValue;
    private String details;
    private LocalDateTime createdAt;

    public static AuditLogDTO from(AuditLog log) {
        return AuditLogDTO.builder()
                .id(log.getId())
                .bugId(log.getBugId())
                .bugTitle(log.getBugTitle())
                .action(log.getAction().name())
                .performedBy(log.getPerformedBy())
                .oldValue(log.getOldValue())
                .newValue(log.getNewValue())
                .details(log.getDetails())
                .createdAt(log.getCreatedAt())
                .build();
    }
}
