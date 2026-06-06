package com.hospital.dto;

import lombok.*;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class ReminderDto {

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class Response {
        private Long id;
        private Long medicationId;
        private String medicationName;
        private String dosage;
        private LocalDateTime scheduledTime;
        private Integer advanceMinutes;
        private String status;
        private LocalDateTime takenAt;
        private Boolean smsSent;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class PreferenceRequest {
        private Integer advanceNotificationMinutes;
        private Boolean smsEnabled;
        private Boolean inAppEnabled;
        private LocalTime quietHoursStart;
        private LocalTime quietHoursEnd;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class PreferenceResponse {
        private Long id;
        private Integer advanceNotificationMinutes;
        private Boolean smsEnabled;
        private Boolean inAppEnabled;
        private LocalTime quietHoursStart;
        private LocalTime quietHoursEnd;
    }
}
