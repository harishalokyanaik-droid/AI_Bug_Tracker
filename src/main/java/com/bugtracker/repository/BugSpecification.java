package com.bugtracker.repository;

import com.bugtracker.dto.BugSearchDTO;
import com.bugtracker.model.Bug;
import jakarta.persistence.criteria.*;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

/**
 * JPA Specification for dynamic, multi-criteria bug filtering.
 */
public class BugSpecification {

    private BugSpecification() {}

    public static Specification<Bug> fromSearch(BugSearchDTO search) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Keyword search in title or description
            if (search.getKeyword() != null && !search.getKeyword().isBlank()) {
                String pattern = "%" + search.getKeyword().toLowerCase() + "%";
                Predicate titleMatch = cb.like(cb.lower(root.get("title")), pattern);
                Predicate descMatch  = cb.like(cb.lower(root.get("description")), pattern);
                predicates.add(cb.or(titleMatch, descMatch));
            }

            if (search.getStatus() != null) {
                predicates.add(cb.equal(root.get("status"), search.getStatus()));
            }

            if (search.getPriority() != null) {
                predicates.add(cb.equal(root.get("priority"), search.getPriority()));
            }

            if (search.getDeveloperId() != null) {
                predicates.add(cb.equal(root.get("assignedDeveloper").get("id"),
                        search.getDeveloperId()));
            }

            if (Boolean.TRUE.equals(search.getUnassigned())) {
                predicates.add(cb.isNull(root.get("assignedDeveloper")));
            }

            // Apply sort direction
            boolean isAsc = "asc".equalsIgnoreCase(search.getSortDir());
            String sortField = resolveSortField(search.getSortBy());
            query.orderBy(isAsc
                    ? cb.asc(root.get(sortField))
                    : cb.desc(root.get(sortField)));

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static String resolveSortField(String sortBy) {
        return switch (sortBy == null ? "createdAt" : sortBy) {
            case "title"    -> "title";
            case "priority" -> "priority";
            case "status"   -> "status";
            case "updatedAt"-> "updatedAt";
            default         -> "createdAt";
        };
    }
}
