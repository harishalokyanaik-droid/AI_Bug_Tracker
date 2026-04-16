package com.bugtracker.controller;

import com.bugtracker.dto.ApiResponse;
import com.bugtracker.dto.BugDTO;
import com.bugtracker.dto.DeveloperDTO;
import com.bugtracker.service.BugService;
import com.bugtracker.service.DeveloperService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/developers")
@RequiredArgsConstructor
public class DeveloperController {

    private final DeveloperService developerService;
    private final BugService bugService;

    @PostMapping
    public ResponseEntity<ApiResponse<DeveloperDTO>> createDeveloper(
            @Valid @RequestBody DeveloperDTO dto) {
        log.info("POST /api/developers - email: {}", dto.getEmail());
        DeveloperDTO created = developerService.createDeveloper(dto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(created, "Developer created successfully"));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<DeveloperDTO>>> getAllDevelopers() {
        List<DeveloperDTO> developers = developerService.getDevelopersWithBugCounts();
        return ResponseEntity.ok(ApiResponse.success(developers, "Developers fetched successfully"));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<DeveloperDTO>> getDeveloperById(@PathVariable Long id) {
        DeveloperDTO developer = developerService.getDeveloperById(id);
        return ResponseEntity.ok(ApiResponse.success(developer, "Developer fetched successfully"));
    }

    @GetMapping("/email/{email}")
    public ResponseEntity<ApiResponse<DeveloperDTO>> getDeveloperByEmail(
            @PathVariable String email) {
        DeveloperDTO developer = developerService.getDeveloperByEmail(email);
        return ResponseEntity.ok(ApiResponse.success(developer, "Developer fetched successfully"));
    }

    @GetMapping("/{id}/bugs")
    public ResponseEntity<ApiResponse<List<BugDTO>>> getDeveloperBugs(@PathVariable Long id) {
        List<BugDTO> bugs = bugService.getBugsByDeveloper(id);
        return ResponseEntity.ok(ApiResponse.success(bugs, "Developer bugs fetched successfully"));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<DeveloperDTO>> updateDeveloper(
            @PathVariable Long id,
            @Valid @RequestBody DeveloperDTO dto) {
        DeveloperDTO updated = developerService.updateDeveloper(id, dto);
        return ResponseEntity.ok(ApiResponse.success(updated, "Developer updated successfully"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteDeveloper(@PathVariable Long id) {
        developerService.deleteDeveloper(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Developer deleted successfully"));
    }
}
