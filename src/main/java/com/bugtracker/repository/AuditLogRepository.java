package com.bugtracker.repository;

import com.bugtracker.model.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findByBugIdOrderByCreatedAtDesc(Long bugId);

    Page<AuditLog> findByActionOrderByCreatedAtDesc(AuditLog.AuditAction action, Pageable pageable);

    Page<AuditLog> findAllByOrderByCreatedAtDesc(Pageable pageable);

    List<AuditLog> findByPerformedByOrderByCreatedAtDesc(String performedBy);

    long countByCreatedAtAfter(LocalDateTime since);

    List<AuditLog> findByBugIdAndAction(Long bugId, AuditLog.AuditAction action);
}
