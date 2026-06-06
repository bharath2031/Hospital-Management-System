package com.hospital.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

/**
 * Authentication request/response DTOs.
 */
public class AuthDto {

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class LoginRequest {
        @NotBlank(message = "System ID is required")
        private String systemId;

        @NotBlank(message = "Password is required")
        private String password;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class RegisterRequest {
        @NotBlank(message = "Email is required")
        private String email;

        @NotBlank(message = "Password is required")
        @Size(min = 6, message = "Password must be at least 6 characters")
        private String password;

        @NotBlank(message = "Full name is required")
        private String fullName;

        @NotBlank(message = "Mobile number is required")
        private String phoneNumber;

        @NotBlank(message = "Role is required")
        private String role;
        
        // Patient specific fields
        private java.time.LocalDate dateOfBirth;
        private String gender;
        private String bloodType;
        private String address;
        private String emergencyContactName;
        private String emergencyContactPhone;
        private String medicalHistory;
        private String allergies;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class AuthResponse {
        private String token;
        private String systemId;
        private String fullName;
        private String role;
        private Long userId;
        private Long patientId;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class UserProfile {
        private Long id;
        private String systemId;
        private String fullName;
        private String phoneNumber;
        private String role;
        private Long patientId;
    }
}
