package com.hospital.dto;

import jakarta.validation.constraints.NotNull;
import lombok.*;
import java.time.LocalDateTime;

public class AppointmentDto {

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class CreateRequest {
        @NotNull(message = "Patient ID is required")
        private Long patientId;
        private Long doctorId;
        @NotNull(message = "Appointment date is required")
        private LocalDateTime appointmentDate;
        private String type;
        private String notes;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class PatientRequest {
        @NotNull(message = "Appointment date is required")
        private LocalDateTime appointmentDate;
        private String type;
        private String notes;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class UpdateRequest {
        private LocalDateTime appointmentDate;
        private Long doctorId;
        private String type;
        private String status;
        private String notes;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class Response {
        private Long id;
        private Long patientId;
        private String patientName;
        private Long doctorId;
        private String doctorName;
        private LocalDateTime appointmentDate;
        private String type;
        private String status;
        private String notes;
        private LocalDateTime createdAt;
    }
}
