package com.hospital.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class TreatmentDto {

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class CreateRequest {
        @NotBlank(message = "Diagnosis is required")
        private String diagnosis;
        private String treatmentPlan;
        private String doctorNotes;
        @NotNull(message = "Start date is required")
        private LocalDate startDate;
        private LocalDate endDate;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class UpdateRequest {
        private String diagnosis;
        private String treatmentPlan;
        private String doctorNotes;
        private String status;
        private LocalDate startDate;
        private LocalDate endDate;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class Response {
        private Long id;
        private Long patientId;
        private String patientName;
        private String diagnosis;
        private String treatmentPlan;
        private String doctorNotes;
        private String prescribedByName;
        private String status;
        private LocalDate startDate;
        private LocalDate endDate;
        private LocalDateTime createdAt;
    }
}
