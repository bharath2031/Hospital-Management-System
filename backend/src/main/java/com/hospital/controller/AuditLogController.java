package com.hospital.controller;

import com.hospital.dto.AuditLogDto;
import com.hospital.service.AuditLogService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/staff/audit-logs")
@PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'ADMIN')")
public class AuditLogController {

    private final AuditLogService auditLogService;

    public AuditLogController(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @GetMapping
    public ResponseEntity<List<AuditLogDto.Response>> getLogs(
            @RequestParam(required = false) Long staffId,
            @RequestParam(required = false) Long patientId,
            @RequestParam(required = false) String actionType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate) {
        
        // If no filters provided, return all logs
        if (staffId == null && patientId == null && actionType == null && startDate == null && endDate == null) {
            return ResponseEntity.ok(auditLogService.getAllLogs());
        }
        
        return ResponseEntity.ok(auditLogService.getFilteredLogs(staffId, patientId, actionType, startDate, endDate));
    }
}
