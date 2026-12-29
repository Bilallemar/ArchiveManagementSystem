package com.MCIT.ArchiveManagementSystem.dtos;

import java.time.LocalDate;

/** Filters of the audit log list. A null or empty value means "no filter". */
public record AuditLogFilter(
        String action,
        String tableName,
        String username,
        Long recordId,
        String search,
        LocalDate from,
        LocalDate to) {
}
