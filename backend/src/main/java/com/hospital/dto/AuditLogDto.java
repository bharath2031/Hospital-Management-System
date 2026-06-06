package com.hospital.dto;

import lombok.*;
import java.time.LocalDateTime;

public class AuditLogDto {

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class Response {
        private Long id;
        private Long staffId;
        private String staffName;
        private String actionType;
        private String entityType;
        private Long entityId;
        private Long patientId;
        private String description;
        private String oldValue;
        private String newValue;
        private String ipAddress;
        private LocalDateTime createdAt;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class FilterRequest {
        private Long staffId;
        private Long patientId;
        private String actionType;
        private LocalDateTime startDate;
        private LocalDateTime endDate;
    }
}
