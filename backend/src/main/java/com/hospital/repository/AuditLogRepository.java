package com.hospital.repository;

import com.hospital.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;

/**
 * AuditLog repository — READ-ONLY operations only.
 * The save() method inherited from JpaRepository is used only for INSERT.
 * No update or delete operations should ever be called on audit logs.
 */
@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    
    List<AuditLog> findAllByOrderByCreatedAtDesc();
    
    @Query("SELECT a FROM AuditLog a WHERE " +
           "(:staffId IS NULL OR a.staffId = :staffId) AND " +
           "(:patientId IS NULL OR a.patientId = :patientId) AND " +
           "(:actionType IS NULL OR a.actionType = :actionType) AND " +
           "(:startDate IS NULL OR a.createdAt >= :startDate) AND " +
           "(:endDate IS NULL OR a.createdAt <= :endDate) " +
           "ORDER BY a.createdAt DESC")
    List<AuditLog> findWithFilters(
            @Param("staffId") Long staffId,
            @Param("patientId") Long patientId,
            @Param("actionType") AuditLog.ActionType actionType,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);
    
    List<AuditLog> findByPatientIdOrderByCreatedAtDesc(Long patientId);
    List<AuditLog> findByStaffIdOrderByCreatedAtDesc(Long staffId);
}
