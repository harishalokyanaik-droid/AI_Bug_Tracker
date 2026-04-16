package com.bugtracker.repository;

import com.bugtracker.model.Bug;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface BugRepository extends JpaRepository<Bug, Long>,
        JpaSpecificationExecutor<Bug> {

    List<Bug> findByAssignedDeveloper_Id(Long developerId);

    List<Bug> findByStatus(Bug.Status status);

    List<Bug> findByPriority(Bug.Priority priority);

    Optional<Bug> findByJiraTicketId(String jiraTicketId);

    List<Bug> findByAssignedDeveloper_Email(String email);

    @Query("SELECT b FROM Bug b WHERE b.assignedDeveloper.id = :devId AND b.status = :status")
    List<Bug> findByDeveloperAndStatus(@Param("devId") Long developerId,
                                       @Param("status") Bug.Status status);

    @Query("SELECT b.assignedDeveloper.name, COUNT(b) FROM Bug b " +
           "WHERE b.assignedDeveloper IS NOT NULL " +
           "GROUP BY b.assignedDeveloper.id, b.assignedDeveloper.name")
    List<Object[]> countBugsByDeveloper();

    @Query("SELECT b.status, COUNT(b) FROM Bug b GROUP BY b.status")
    List<Object[]> countBugsByStatus();

    long countByStatus(Bug.Status status);

    long countByAssignedDeveloper_Id(Long developerId);
}
