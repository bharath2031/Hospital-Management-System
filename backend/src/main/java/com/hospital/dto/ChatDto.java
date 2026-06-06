package com.hospital.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;
import java.time.LocalDateTime;

public class ChatDto {

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class MessageRequest {
        @NotBlank(message = "Message is required")
        private String message;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class MessageResponse {
        private String role;
        private String message;
        private LocalDateTime timestamp;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class ChatResponse {
        private String reply;
        private LocalDateTime timestamp;
    }
}
