package com.bugtracker.service;

import com.bugtracker.model.AuditLog;
import com.bugtracker.model.AuditLog.AuditAction;
import com.bugtracker.model.Bug;
import com.bugtracker.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    // ─── Write helpers (all async, separate transaction so they never
    //     roll back the calling business transaction) ──────────────────

    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logBugCreated(Bug bug, String performedBy) {
        save(AuditLog.builder()
                .bugId(bug.getId())
                .bugTitle(bug.getTitle())
                .action(AuditAction.BUG_CREATED)
                .performedBy(performedBy)
                .newValue(bug.getStatus().name())
                .details("Bug created with priority " + bug.getPriority().name()
                        + (bug.getJiraTicketId() != null ? " | Jira: " + bug.getJiraTicketId() : ""))
                .build());
    }

    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logBugUpdated(Bug bug, String performedBy, String changes) {
        save(AuditLog.builder()
                .bugId(bug.getId())
                .bugTitle(bug.getTitle())
                .action(AuditAction.BUG_UPDATED)
                .performedBy(performedBy)
                .details(changes)
                .build());
    }

    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logBugDeleted(Long bugId, String bugTitle, String performedBy) {
        save(AuditLog.builder()
                .bugId(bugId)
                .bugTitle(bugTitle)
                .action(AuditAction.BUG_DELETED)
                .performedBy(performedBy)
                .details("Bug permanently deleted")
                .build());
    }

    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logBugAssigned(Bug bug, String developerEmail, String performedBy) {
        save(AuditLog.builder()
                .bugId(bug.getId())
                .bugTitle(bug.getTitle())
                .action(AuditAction.BUG_ASSIGNED)
                .performedBy(performedBy)
                .newValue(developerEmail)
                .details("Assigned to " + developerEmail)
                .build());
    }

    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logBugUnassigned(Bug bug, String previousDeveloper, String performedBy) {
        save(AuditLog.builder()
                .bugId(bug.getId())
                .bugTitle(bug.getTitle())
                .action(AuditAction.BUG_UNASSIGNED)
                .performedBy(performedBy)
                .oldValue(previousDeveloper)
                .details("Unassigned from " + previousDeveloper)
                .build());
    }

    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logStatusChange(Bug bug, String oldStatus, String newStatus, String performedBy) {
        save(AuditLog.builder()
                .bugId(bug.getId())
                .bugTitle(bug.getTitle())
                .action(AuditAction.STATUS_CHANGED)
                .performedBy(performedBy)
                .oldValue(oldStatus)
                .newValue(newStatus)
                .details("Status changed from " + oldStatus + " to " + newStatus)
                .build());
    }

    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logJiraTicketCreated(Bug bug, String jiraTicketId) {
        save(AuditLog.builder()
                .bugId(bug.getId())
                .bugTitle(bug.getTitle())
                .action(AuditAction.JIRA_TICKET_CREATED)
                .performedBy("SYSTEM")
                .newValue(jiraTicketId)
                .details("Jira ticket created: " + jiraTicketId)
                .build());
    }

    // ─── Read helpers ────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<AuditLog> getBugHistory(Long bugId) {
        return auditLogRepository.findByBugIdOrderByCreatedAtDesc(bugId);
    }

    @Transactional(readOnly = true)
    public Page<AuditLog> getRecentActivity(int page, int size) {
        return auditLogRepository.findAllByOrderByCreatedAtDesc(
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    // ─── Private ─────────────────────────────────────────────────────

    private void save(AuditLog entry) {
        try {
            auditLogRepository.save(entry);
            log.debug("Audit: [{}] bug={} by={}", entry.getAction(), entry.getBugId(), entry.getPerformedBy());
        } catch (Exception e) {
            log.error("Failed to write audit log: {}", e.getMessage());
        }
    }
}
