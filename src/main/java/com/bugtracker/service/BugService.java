package com.bugtracker.service;

import com.bugtracker.dto.BugDTO;
import com.bugtracker.dto.BugSearchDTO;
import com.bugtracker.exception.BugNotFoundException;
import com.bugtracker.exception.DeveloperNotFoundException;
import com.bugtracker.model.Bug;
import com.bugtracker.model.Developer;
import com.bugtracker.notification.EmailNotificationService;
import com.bugtracker.notification.GoogleChatNotificationService;
import com.bugtracker.repository.BugRepository;
import com.bugtracker.repository.BugSpecification;
import com.bugtracker.repository.DeveloperRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class BugService {

    private final BugRepository           bugRepository;
    private final DeveloperRepository     developerRepository;
    private final JiraService             jiraService;
    private final EmailNotificationService emailService;
    private final GoogleChatNotificationService chatService;
    private final AiSuggestionService     aiSuggestionService;
    private final AuditService            auditService;

    // ─────────────────────────────────────────────────────────────
    // CREATE
    // ─────────────────────────────────────────────────────────────

    public BugDTO createBug(BugDTO dto) {
        log.info("Creating bug: {}", dto.getTitle());

        String suggestion = aiSuggestionService.generateSuggestion(
                dto.getTitle(), dto.getDescription());

        Bug bug = Bug.builder()
                .title(dto.getTitle())
                .description(dto.getDescription())
                .priority(dto.getPriority())
                .status(Bug.Status.OPEN)
                .aiSuggestion(suggestion)
                .build();

        if (dto.getDeveloperId() != null) {
            Developer dev = developerRepository.findById(dto.getDeveloperId())
                    .orElseThrow(() -> new DeveloperNotFoundException(dto.getDeveloperId()));
            bug.setAssignedDeveloper(dev);
        }

        Bug saved = bugRepository.save(bug);

        // Create Jira ticket
        try {
            String ticketId = jiraService.createJiraTicket(saved);
            saved.setJiraTicketId(ticketId);
            saved.setJiraTicketUrl(jiraService.buildTicketUrl(ticketId));
            saved = bugRepository.save(saved);
            auditService.logJiraTicketCreated(saved, ticketId);

            if (saved.getAssignedDeveloper() != null
                    && saved.getAssignedDeveloper().getJiraAccountId() != null) {
                jiraService.assignJiraTicket(ticketId,
                        saved.getAssignedDeveloper().getJiraAccountId());
            }
        } catch (Exception e) {
            log.error("Jira ticket creation failed (non-fatal): {}", e.getMessage());
        }

        auditService.logBugCreated(saved, "SYSTEM");

        chatService.sendNewBugNotification(saved);
        if (saved.getAssignedDeveloper() != null) {
            Developer dev = saved.getAssignedDeveloper();
            emailService.sendBugAssignmentEmail(saved, dev);
            chatService.sendBugAssignmentNotification(saved, dev);
            auditService.logBugAssigned(saved, dev.getEmail(), "SYSTEM");
        }

        log.info("Bug created with ID: {}", saved.getId());
        return BugDTO.fromBug(saved);
    }

    // ─────────────────────────────────────────────────────────────
    // READ
    // ─────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<BugDTO> getAllBugs() {
        return bugRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"))
                .stream().map(BugDTO::fromBug).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public BugDTO getBugById(Long id) {
        return BugDTO.fromBug(bugRepository.findById(id)
                .orElseThrow(() -> new BugNotFoundException(id)));
    }

    @Transactional(readOnly = true)
    public List<BugDTO> getBugsByDeveloper(Long developerId) {
        if (!developerRepository.existsById(developerId))
            throw new DeveloperNotFoundException(developerId);
        return bugRepository.findByAssignedDeveloper_Id(developerId)
                .stream().map(BugDTO::fromBug).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<BugDTO> getBugsByStatus(Bug.Status status) {
        return bugRepository.findByStatus(status)
                .stream().map(BugDTO::fromBug).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<BugDTO> getBugsByPriority(Bug.Priority priority) {
        return bugRepository.findByPriority(priority)
                .stream().map(BugDTO::fromBug).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Page<BugDTO> searchBugs(BugSearchDTO search) {
        Pageable pageable = PageRequest.of(search.getPage(), search.getSize());
        return bugRepository.findAll(BugSpecification.fromSearch(search), pageable)
                .map(BugDTO::fromBug);
    }

    // ─────────────────────────────────────────────────────────────
    // UPDATE
    // ─────────────────────────────────────────────────────────────

    public BugDTO updateBug(Long id, BugDTO dto) {
        log.info("Updating bug ID: {}", id);
        Bug bug = bugRepository.findById(id)
                .orElseThrow(() -> new BugNotFoundException(id));

        List<String> changes = new ArrayList<>();
        if (!bug.getTitle().equals(dto.getTitle()))
            changes.add("title: \"" + bug.getTitle() + "\" → \"" + dto.getTitle() + "\"");
        if (!bug.getPriority().equals(dto.getPriority()))
            changes.add("priority: " + bug.getPriority() + " → " + dto.getPriority());

        boolean descChanged = !bug.getDescription().equals(dto.getDescription());
        bug.setTitle(dto.getTitle());
        bug.setDescription(dto.getDescription());
        bug.setPriority(dto.getPriority());

        if (dto.getStatus() != null) {
            Bug.Status old = bug.getStatus();
            bug.setStatus(dto.getStatus());
            if (!old.equals(dto.getStatus())) {
                changes.add("status: " + old + " → " + dto.getStatus());
                chatService.sendStatusUpdateNotification(bug, old.name(), dto.getStatus().name());
                if (bug.getAssignedDeveloper() != null)
                    emailService.sendStatusUpdateEmail(bug, dto.getStatus().name());
                auditService.logStatusChange(bug, old.name(), dto.getStatus().name(), "API");
            }
        }

        if (descChanged)
            bug.setAiSuggestion(aiSuggestionService.generateSuggestion(
                    dto.getTitle(), dto.getDescription()));

        Bug updated = bugRepository.save(bug);
        if (!changes.isEmpty())
            auditService.logBugUpdated(updated, "API", String.join(" | ", changes));

        return BugDTO.fromBug(updated);
    }

    // ─────────────────────────────────────────────────────────────
    // ASSIGN / UNASSIGN
    // ─────────────────────────────────────────────────────────────

    public BugDTO assignBug(Long bugId, Long developerId) {
        log.info("Assigning bug {} to developer {}", bugId, developerId);
        Bug bug = bugRepository.findById(bugId)
                .orElseThrow(() -> new BugNotFoundException(bugId));
        Developer dev = developerRepository.findById(developerId)
                .orElseThrow(() -> new DeveloperNotFoundException(developerId));

        bug.setAssignedDeveloper(dev);
        if (bug.getStatus() == Bug.Status.OPEN) bug.setStatus(Bug.Status.IN_PROGRESS);
        Bug updated = bugRepository.save(bug);

        if (updated.getJiraTicketId() != null && dev.getJiraAccountId() != null)
            jiraService.assignJiraTicket(updated.getJiraTicketId(), dev.getJiraAccountId());

        emailService.sendBugAssignmentEmail(updated, dev);
        chatService.sendBugAssignmentNotification(updated, dev);
        auditService.logBugAssigned(updated, dev.getEmail(), "API");

        log.info("Bug {} assigned to {} ({})", bugId, dev.getName(), dev.getEmail());
        return BugDTO.fromBug(updated);
    }

    public BugDTO unassignBug(Long bugId) {
        log.info("Unassigning bug {}", bugId);
        Bug bug = bugRepository.findById(bugId)
                .orElseThrow(() -> new BugNotFoundException(bugId));

        String prevDev = bug.getAssignedDeveloper() != null
                ? bug.getAssignedDeveloper().getEmail() : "none";

        bug.setAssignedDeveloper(null);
        bug.setStatus(Bug.Status.OPEN);
        Bug updated = bugRepository.save(bug);
        auditService.logBugUnassigned(updated, prevDev, "API");
        return BugDTO.fromBug(updated);
    }

    public BugDTO updateStatus(Long bugId, Bug.Status newStatus) {
        log.info("Updating status of bug {} to {}", bugId, newStatus);
        Bug bug = bugRepository.findById(bugId)
                .orElseThrow(() -> new BugNotFoundException(bugId));

        String old = bug.getStatus().name();
        bug.setStatus(newStatus);
        Bug updated = bugRepository.save(bug);

        chatService.sendStatusUpdateNotification(updated, old, newStatus.name());
        if (updated.getAssignedDeveloper() != null)
            emailService.sendStatusUpdateEmail(updated, newStatus.name());
        auditService.logStatusChange(updated, old, newStatus.name(), "API");

        return BugDTO.fromBug(updated);
    }

    // ─────────────────────────────────────────────────────────────
    // DELETE
    // ─────────────────────────────────────────────────────────────

    public void deleteBug(Long id) {
        Bug bug = bugRepository.findById(id)
                .orElseThrow(() -> new BugNotFoundException(id));
        String title = bug.getTitle();
        bugRepository.deleteById(id);
        auditService.logBugDeleted(id, title, "API");
    }

    // ─────────────────────────────────────────────────────────────
    // STATS / AUDIT
    // ─────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public Map<String, Object> getDashboardStats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalBugs",      bugRepository.count());
        stats.put("openBugs",       bugRepository.countByStatus(Bug.Status.OPEN));
        stats.put("inProgressBugs", bugRepository.countByStatus(Bug.Status.IN_PROGRESS));
        stats.put("resolvedBugs",   bugRepository.countByStatus(Bug.Status.RESOLVED));
        stats.put("closedBugs",     bugRepository.countByStatus(Bug.Status.CLOSED));

        Map<String, Long> perDev = new LinkedHashMap<>();
        bugRepository.countBugsByDeveloper()
                .forEach(r -> perDev.put((String) r[0], (Long) r[1]));
        stats.put("bugsPerDeveloper", perDev);

        Map<String, Long> perStatus = new LinkedHashMap<>();
        bugRepository.countBugsByStatus()
                .forEach(r -> perStatus.put(r[0].toString(), (Long) r[1]));
        stats.put("bugsPerStatus", perStatus);

        return stats;
    }
}
