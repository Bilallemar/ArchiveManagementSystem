package com.MCIT.ArchiveManagementSystem.services.impl;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import com.MCIT.ArchiveManagementSystem.dtos.AuditLogFilter;
import com.MCIT.ArchiveManagementSystem.models.AuditLog;
import com.MCIT.ArchiveManagementSystem.repositories.AuditLogRepository;
import com.MCIT.ArchiveManagementSystem.services.AuditLogService;

import jakarta.persistence.criteria.Predicate;

@Service
public class AuditLogServiceImpl implements AuditLogService {

    private static final int MAX_PAGE_SIZE = 100;

    private final AuditLogRepository auditLogRepository;

    public AuditLogServiceImpl(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Override
    public void logAction(String action, String username, String tableName, Long recordId, String recordContent) {
        AuditLog log = new AuditLog();
        log.setAction(action);
        log.setUsername(username);
        log.setTableName(tableName);
        log.setRecordId(recordId);
        log.setRecordContent(recordContent);
        log.setTimestamp(LocalDateTime.now());
        auditLogRepository.save(log);
    }

    @Override
    public Page<AuditLog> search(AuditLogFilter filter, int page, int size) {
        PageRequest pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "timestamp", "id"));
        return auditLogRepository.findAll(matches(filter, filter.action()), pageable);
    }

    @Override
    public Map<String, Long> countByAction(AuditLogFilter filter) {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (String action : List.of("CREATE", "UPDATE", "DELETE")) {
            counts.put(action, auditLogRepository.count(matches(filter, action)));
        }
        counts.put("TOTAL", auditLogRepository.count(matches(filter, null)));
        return counts;
    }

    @Override
    public Map<String, List<String>> getFilterOptions() {
        return Map.of(
                "usernames", auditLogRepository.findUsernames(),
                "tableNames", auditLogRepository.findTableNames());
    }

    private Specification<AuditLog> matches(AuditLogFilter filter, String action) {
        return (root, query, cb) -> {
            List<Predicate> conditions = new ArrayList<>();
            if (hasText(action)) {
                conditions.add(cb.equal(root.get("action"), action));
            }
            if (hasText(filter.tableName())) {
                conditions.add(cb.equal(root.get("tableName"), filter.tableName()));
            }
            if (hasText(filter.username())) {
                conditions.add(cb.equal(root.get("username"), filter.username()));
            }
            if (filter.recordId() != null) {
                conditions.add(cb.equal(root.get("recordId"), filter.recordId()));
            }
            if (filter.from() != null) {
                conditions.add(cb.greaterThanOrEqualTo(
                        root.<LocalDateTime>get("timestamp"), filter.from().atStartOfDay()));
            }
            if (filter.to() != null) {
                // the whole last day is included
                conditions.add(cb.lessThan(
                        root.<LocalDateTime>get("timestamp"), filter.to().plusDays(1).atStartOfDay()));
            }
            if (hasText(filter.search())) {
                String term = filter.search().trim();
                Predicate inContent = cb.greaterThan(
                        cb.locate(cb.lower(root.<String>get("recordContent")), term.toLowerCase()), 0);
                conditions.add(term.matches("\\d{1,18}")
                        ? cb.or(inContent, cb.equal(root.get("recordId"), Long.valueOf(term)))
                        : inContent);
            }
            return cb.and(conditions.toArray(new Predicate[0]));
        };
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
