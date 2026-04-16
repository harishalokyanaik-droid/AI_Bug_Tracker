package com.bugtracker.controller;

import com.bugtracker.dto.ApiResponse;
import com.bugtracker.dto.BugDTO;
import com.bugtracker.dto.BugSearchDTO;
import com.bugtracker.model.Bug;
import com.bugtracker.service.BugService;
import org.springframework.data.domain.Page;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/bugs")
@RequiredArgsConstructor
public class BugController {

    private final BugService bugService;

    // ─── CREATE ───────────────────────────────────────────────────

    @PostMapping
    public ResponseEntity<ApiResponse<BugDTO>> createBug(@Valid @RequestBody BugDTO dto) {
        log.info("POST /api/bugs - title: {}", dto.getTitle());
        BugDTO created = bugService.createBug(dto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(created, "Bug created successfully"));
    }

    // ─── READ ─────────────────────────────────────────────────────

    @GetMapping
    public ResponseEntity<ApiResponse<List<BugDTO>>> getAllBugs(
            @RequestParam(required = false) Bug.Status status,
            @RequestParam(required = false) Bug.Priority priority,
            @RequestParam(required = false) Long developerId) {

        List<BugDTO> bugs;
        if (developerId != null) {
            bugs = bugService.getBugsByDeveloper(developerId);
        } else if (status != null) {
            bugs = bugService.getBugsByStatus(status);
        } else if (priority != null) {
            bugs = bugService.getBugsByPriority(priority);
        } else {
            bugs = bugService.getAllBugs();
        }
        return ResponseEntity.ok(ApiResponse.success(bugs, "Bugs fetched successfully"));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<BugDTO>> getBugById(@PathVariable Long id) {
        log.info("GET /api/bugs/{}", id);
        BugDTO bug = bugService.getBugById(id);
        return ResponseEntity.ok(ApiResponse.success(bug, "Bug fetched successfully"));
    }

    // ─── UPDATE ───────────────────────────────────────────────────

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<BugDTO>> updateBug(
            @PathVariable Long id,
            @Valid @RequestBody BugDTO dto) {
        log.info("PUT /api/bugs/{}", id);
        BugDTO updated = bugService.updateBug(id, dto);
        return ResponseEntity.ok(ApiResponse.success(updated, "Bug updated successfully"));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<BugDTO>> updateStatus(
            @PathVariable Long id,
            @RequestParam Bug.Status status) {
        log.info("PATCH /api/bugs/{}/status -> {}", id, status);
        BugDTO updated = bugService.updateStatus(id, status);
        return ResponseEntity.ok(ApiResponse.success(updated, "Bug status updated to " + status));
    }

    // ─── ASSIGN ───────────────────────────────────────────────────

    @PatchMapping("/{bugId}/assign/{developerId}")
    public ResponseEntity<ApiResponse<BugDTO>> assignBug(
            @PathVariable Long bugId,
            @PathVariable Long developerId) {
        log.info("PATCH /api/bugs/{}/assign/{}", bugId, developerId);
        BugDTO updated = bugService.assignBug(bugId, developerId);
        return ResponseEntity.ok(ApiResponse.success(updated, "Bug assigned successfully"));
    }

    // ─── DELETE ───────────────────────────────────────────────────

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteBug(@PathVariable Long id) {
        log.info("DELETE /api/bugs/{}", id);
        bugService.deleteBug(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Bug deleted successfully"));
    }

    // ─── SEARCH ───────────────────────────────────────────────────

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<Page<BugDTO>>> searchBugs(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Bug.Status status,
            @RequestParam(required = false) Bug.Priority priority,
            @RequestParam(required = false) Long developerId,
            @RequestParam(required = false) Boolean unassigned,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {

        BugSearchDTO search = BugSearchDTO.builder()
                .keyword(keyword).status(status).priority(priority)
                .developerId(developerId).unassigned(unassigned)
                .page(page).size(size).sortBy(sortBy).sortDir(sortDir)
                .build();

        Page<BugDTO> result = bugService.searchBugs(search);
        return ResponseEntity.ok(ApiResponse.success(result, "Search completed"));
    }

    // ─── UNASSIGN ─────────────────────────────────────────────────

    @PatchMapping("/{id}/unassign")
    public ResponseEntity<ApiResponse<BugDTO>> unassignBug(@PathVariable Long id) {
        BugDTO updated = bugService.unassignBug(id);
        return ResponseEntity.ok(ApiResponse.success(updated, "Bug unassigned"));
    }

    // ─── STATS ────────────────────────────────────────────────────

    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getStats() {
        Map<String, Object> stats = bugService.getDashboardStats();
        return ResponseEntity.ok(ApiResponse.success(stats, "Stats fetched successfully"));
    }
}
