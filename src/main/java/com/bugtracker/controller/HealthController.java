package com.bugtracker.controller;

import com.bugtracker.dto.ApiResponse;
import com.bugtracker.repository.AuditLogRepository;
import com.bugtracker.repository.BugRepository;
import com.bugtracker.repository.DeveloperRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/health")
@RequiredArgsConstructor
public class HealthController {

    private final BugRepository       bugRepository;
    private final DeveloperRepository developerRepository;
    private final AuditLogRepository  auditLogRepository;

    private static final LocalDateTime START_TIME = LocalDateTime.now();

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> health() {
        Map<String, Object> info = new LinkedHashMap<>();

        // Application status
        info.put("status",    "UP");
        info.put("timestamp", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        info.put("startedAt", START_TIME.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));

        // Uptime in seconds
        long uptimeMs = ManagementFactory.getRuntimeMXBean().getUptime();
        info.put("uptimeSeconds", uptimeMs / 1000);

        // JVM memory
        MemoryMXBean mem = ManagementFactory.getMemoryMXBean();
        Map<String, Object> memory = new LinkedHashMap<>();
        memory.put("heapUsedMB",  mem.getHeapMemoryUsage().getUsed()      / (1024 * 1024));
        memory.put("heapMaxMB",   mem.getHeapMemoryUsage().getMax()        / (1024 * 1024));
        memory.put("nonHeapMB",   mem.getNonHeapMemoryUsage().getUsed()    / (1024 * 1024));
        info.put("jvmMemory", memory);

        // Database counts
        Map<String, Object> db = new LinkedHashMap<>();
        try {
            db.put("status",     "UP");
            db.put("bugs",       bugRepository.count());
            db.put("developers", developerRepository.count());
            db.put("auditLogs",  auditLogRepository.count());
        } catch (Exception e) {
            db.put("status", "DOWN");
            db.put("error",  e.getMessage());
        }
        info.put("database", db);

        // Thread pool
        Map<String, Object> threads = new LinkedHashMap<>();
        threads.put("active",     Thread.activeCount());
        threads.put("totalStarted", ManagementFactory.getThreadMXBean().getTotalStartedThreadCount());
        info.put("threads", threads);

        return ResponseEntity.ok(ApiResponse.success(info, "System is healthy"));
    }

    @GetMapping("/ping")
    public ResponseEntity<String> ping() {
        return ResponseEntity.ok("pong");
    }
}
