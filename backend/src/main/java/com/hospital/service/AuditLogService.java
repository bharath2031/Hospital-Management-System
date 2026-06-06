package com.hospital.service;

import com.hospital.entity.AuditLog;
import com.hospital.repository.AuditLogRepository;
import com.hospital.dto.AuditLogDto;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Audit Log Service — INSERT-ONLY service for immutable audit records.
 * No update or delete methods are provided intentionally.
 * All staff actions on patient records are logged here.
 */
@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    /**
     * Record an audit log entry — this is the only write operation.
     * Once created, audit logs cannot be modified or deleted.
     */
    public void logAction(Long staffId, String staffName, AuditLog.ActionType actionType,
                          String entityType, Long entityId, Long patientId,
                          String description, String oldValue, String newValue,
                          String ipAddress) {
        AuditLog log = AuditLog.builder()
                .staffId(staffId)
                .staffName(staffName)
                .actionType(actionType)
                .entityType(entityType)
                .entityId(entityId)
                .patientId(patientId)
                .description(description)
                .oldValue(oldValue)
                .newValue(newValue)
                .ipAddress(ipAddress)
                .isImmutable(true)
                .build();
        auditLogRepository.save(log);
    }

    /** Get all audit logs ordered by most recent */
    public List<AuditLogDto.Response> getAllLogs() {
        return auditLogRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    /** Get audit logs with optional filters */
    public List<AuditLogDto.Response> getFilteredLogs(Long staffId, Long patientId,
                                                       String actionType,
                                                       LocalDateTime startDate,
                                                       LocalDateTime endDate) {
        AuditLog.ActionType type = null;
        if (actionType != null && !actionType.isEmpty()) {
            try {
                type = AuditLog.ActionType.valueOf(actionType.toUpperCase());
            } catch (IllegalArgumentException ignored) {}
        }

        return auditLogRepository.findWithFilters(staffId, patientId, type, startDate, endDate)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    /** Convert entity to DTO */
    private AuditLogDto.Response toResponse(AuditLog log) {
        return AuditLogDto.Response.builder()
                .id(log.getId())
                .staffId(log.getStaffId())
                .staffName(log.getStaffName())
                .actionType(log.getActionType().name())
                .entityType(log.getEntityType())
                .entityId(log.getEntityId())
                .patientId(log.getPatientId())
                .description(log.getDescription())
                .oldValue(log.getOldValue())
                .newValue(log.getNewValue())
                .ipAddress(log.getIpAddress())
                .createdAt(log.getCreatedAt())
                .build();
    }
}
