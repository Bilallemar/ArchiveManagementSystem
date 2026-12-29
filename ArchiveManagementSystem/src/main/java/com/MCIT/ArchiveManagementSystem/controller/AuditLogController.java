package com.MCIT.ArchiveManagementSystem.controller;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.MCIT.ArchiveManagementSystem.dtos.AuditLogFilter;
import com.MCIT.ArchiveManagementSystem.models.AuditLog;
import com.MCIT.ArchiveManagementSystem.services.AuditLogService;

@RestController
@RequestMapping("/api/audit")
@PreAuthorize("hasRole('ROLE_ADMIN')")
public class AuditLogController {

    private final AuditLogService auditLogService;

    public AuditLogController(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @GetMapping
    public Page<AuditLog> search(
            @RequestParam(name = "action", required = false) String action,
            @RequestParam(name = "tableName", required = false) String tableName,
            @RequestParam(name = "username", required = false) String username,
            @RequestParam(name = "recordId", required = false) Long recordId,
            @RequestParam(name = "search", required = false) String search,
            @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size) {
        return auditLogService.search(
                new AuditLogFilter(action, tableName, username, recordId, search, from, to), page, size);
    }

    @GetMapping("/summary")
    public Map<String, Long> summary(
            @RequestParam(name = "tableName", required = false) String tableName,
            @RequestParam(name = "username", required = false) String username,
            @RequestParam(name = "search", required = false) String search,
            @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return auditLogService.countByAction(
                new AuditLogFilter(null, tableName, username, null, search, from, to));
    }

    @GetMapping("/filters")
    public Map<String, List<String>> filters() {
        return auditLogService.getFilterOptions();
    }
}
