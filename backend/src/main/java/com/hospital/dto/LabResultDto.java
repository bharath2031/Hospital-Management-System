package com.hospital.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class LabResultDto {

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class CreateRequest {
        @NotBlank(message = "Test name is required")
        private String testName;
        private String result;
        private String unit;
        private String referenceRange;
        @NotNull(message = "Test date is required")
        private LocalDate testDate;
        private String notes;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class Response {
        private Long id;
        private Long patientId;
        private String patientName;
        private String testName;
        private String result;
        private String unit;
        private String referenceRange;
        private LocalDate testDate;
        private String orderedByName;
        private String status;
        private String notes;
        private LocalDateTime createdAt;
    }
}
