package com.bugtracker.controller;

import com.bugtracker.dto.ApiResponse;
import com.bugtracker.dto.AuditLogDTO;
import com.bugtracker.model.AuditLog;
import com.bugtracker.service.AuditService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/api/audit")
@RequiredArgsConstructor
public class AuditController {

    private final AuditService auditService;

    /**
     * Full activity feed, newest first, paginated.
     * GET /api/audit?page=0&size=50
     */
    @GetMapping
    public ResponseEntity<ApiResponse<Page<AuditLogDTO>>> getRecentActivity(
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "50") int size) {

        Page<AuditLogDTO> result = auditService
                .getRecentActivity(page, size)
                .map(AuditLogDTO::from);

        return ResponseEntity.ok(ApiResponse.success(result, "Audit log fetched"));
    }

    /**
     * Full history for a single bug.
     * GET /api/audit/bugs/{bugId}
     */
    @GetMapping("/bugs/{bugId}")
    public ResponseEntity<ApiResponse<List<AuditLogDTO>>> getBugHistory(
            @PathVariable Long bugId) {

        List<AuditLogDTO> history = auditService.getBugHistory(bugId)
                .stream().map(AuditLogDTO::from).collect(Collectors.toList());

        return ResponseEntity.ok(ApiResponse.success(history,
                "History for bug #" + bugId));
    }
}
