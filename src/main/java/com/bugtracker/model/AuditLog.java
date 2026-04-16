package com.bugtracker.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

/**
 * Immutable audit record for every significant action on a bug.
 * Written by AuditService; never updated or deleted.
 */
@Entity
@Table(name = "audit_logs",
       indexes = {
           @Index(name = "idx_audit_bug_id",    columnList = "bug_id"),
           @Index(name = "idx_audit_action",    columnList = "action"),
           @Index(name = "idx_audit_created_at",columnList = "created_at")
       })
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "bug_id")
    private Long bugId;

    @Column(name = "bug_title", length = 255)
    private String bugTitle;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private AuditAction action;

    @Column(name = "performed_by", length = 150)
    private String performedBy;        // developer email or "SYSTEM"

    @Column(name = "old_value", length = 500)
    private String oldValue;

    @Column(name = "new_value", length = 500)
    private String newValue;

    @Column(length = 1000)
    private String details;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public enum AuditAction {
        BUG_CREATED,
        BUG_UPDATED,
        BUG_DELETED,
        BUG_ASSIGNED,
        BUG_UNASSIGNED,
        STATUS_CHANGED,
        PRIORITY_CHANGED,
        JIRA_TICKET_CREATED,
        DEVELOPER_CREATED,
        DEVELOPER_UPDATED,
        DEVELOPER_DELETED
    }
}
