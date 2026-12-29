package com.MCIT.ArchiveManagementSystem.repositories;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import com.MCIT.ArchiveManagementSystem.models.AuditLog;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long>, JpaSpecificationExecutor<AuditLog> {

    @Query("SELECT DISTINCT a.username FROM AuditLog a WHERE a.username IS NOT NULL ORDER BY a.username")
    List<String> findUsernames();

    @Query("SELECT DISTINCT a.tableName FROM AuditLog a WHERE a.tableName IS NOT NULL ORDER BY a.tableName")
    List<String> findTableNames();
}
