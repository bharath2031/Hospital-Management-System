package com.hospital.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Patient data transfer objects for API communication.
 */
public class PatientDto {

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class CreateRequest {
        @NotBlank(message = "Full name is required")
        private String fullName;
        private String phoneNumber;
        private LocalDate dateOfBirth;
        private String gender;
        private String bloodType;
        private String address;
        private String emergencyContactName;
        private String emergencyContactPhone;
        private String medicalHistory;
        private String allergies;
        private String insuranceNumber;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class UpdateRequest {
        private String fullName;
        private String phoneNumber;
        private LocalDate dateOfBirth;
        private String gender;
        private String bloodType;
        private String address;
        private String emergencyContactName;
        private String emergencyContactPhone;
        private String medicalHistory;
        private String allergies;
        private String insuranceNumber;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class Response {
        private Long id;
        private Long userId;
        private String systemId;
        private String fullName;
        private String phoneNumber;
        private LocalDate dateOfBirth;
        private String gender;
        private String bloodType;
        private String address;
        private String emergencyContactName;
        private String emergencyContactPhone;
        private String medicalHistory;
        private String allergies;
        private String insuranceNumber;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }
}
