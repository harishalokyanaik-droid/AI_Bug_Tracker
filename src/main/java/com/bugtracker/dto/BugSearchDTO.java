package com.bugtracker.dto;

import com.bugtracker.model.Bug;
import lombok.*;

/**
 * Used for multi-criteria bug searches via query parameters.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BugSearchDTO {

    private String keyword;          // searches title + description
    private Bug.Status status;
    private Bug.Priority priority;
    private Long developerId;
    private Boolean unassigned;      // true = only unassigned bugs

    // Pagination
    @Builder.Default
    private int page = 0;

    @Builder.Default
    private int size = 20;

    // Sorting
    @Builder.Default
    private String sortBy = "createdAt";

    @Builder.Default
    private String sortDir = "desc";
}
