package com.hospital.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

public class StaffDto {

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class CreateStaffRequest {
        @NotBlank(message = "Full name is required")
        private String fullName;
        
        private String phoneNumber;
        
        @NotBlank(message = "Password is required")
        private String password;
        
        @NotBlank(message = "Qualification is required")
        private String qualification;
        
        @NotBlank(message = "Specialization is required")
        private String specialization;

        @NotBlank(message = "Role is required")
        private String role; // "DOCTOR" or "NURSE"
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class StaffResponse {
        private Long id;
        private String systemId;
        private String fullName;
        private String phoneNumber;
        private String qualification;
        private String specialization;
        private String role;
        private Boolean isAvailable;
    }
}
