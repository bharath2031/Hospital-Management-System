package com.hospital.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Medication data transfer objects.
 */
public class MedicationDto {

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class CreateRequest {
        @NotBlank(message = "Medication name is required")
        private String name;
        @NotBlank(message = "Dosage is required")
        private String dosage;
        @NotBlank(message = "Frequency is required")
        private String frequency;
        @NotNull(message = "Frequency hours is required")
        private Integer frequencyHours;
        private Integer durationDays;
        @NotNull(message = "Start date is required")
        private LocalDate startDate;
        private LocalDate endDate;
        private String notes;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class UpdateRequest {
        private String name;
        private String dosage;
        private String frequency;
        private Integer frequencyHours;
        private Integer durationDays;
        private LocalDate startDate;
        private LocalDate endDate;
        private String status;
        private String notes;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class Response {
        private Long id;
        private Long patientId;
        private String patientName;
        private String name;
        private String dosage;
        private String frequency;
        private Integer frequencyHours;
        private Integer durationDays;
        private LocalDate startDate;
        private LocalDate endDate;
        private String prescribedByName;
        private String status;
        private String notes;
        private LocalDateTime createdAt;
    }
}
