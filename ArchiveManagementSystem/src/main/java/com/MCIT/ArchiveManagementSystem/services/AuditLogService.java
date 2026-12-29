package com.MCIT.ArchiveManagementSystem.services;

import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;

import com.MCIT.ArchiveManagementSystem.dtos.AuditLogFilter;
import com.MCIT.ArchiveManagementSystem.models.AuditLog;

public interface AuditLogService {

    void logAction(String action, String username, String tableName, Long recordId, String recordContent);

    /** One page of logs, newest first. */
    Page<AuditLog> search(AuditLogFilter filter, int page, int size);

    /** Number of logs per action. The action of the filter itself is ignored. */
    Map<String, Long> countByAction(AuditLogFilter filter);

    /** Users and tables that appear in the logs. */
    Map<String, List<String>> getFilterOptions();
}
