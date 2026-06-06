package com.hospital.controller;

import com.hospital.dto.ChatDto;
import com.hospital.service.AuthService;
import com.hospital.service.ChatbotService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/patient/chat")
@PreAuthorize("hasRole('PATIENT')")
public class ChatbotController {

    private final ChatbotService chatbotService;
    private final AuthService authService;

    public ChatbotController(ChatbotService chatbotService, AuthService authService) {
        this.chatbotService = chatbotService;
        this.authService = authService;
    }

    @PostMapping
    public ResponseEntity<ChatDto.ChatResponse> sendMessage(
            @Valid @RequestBody ChatDto.MessageRequest request,
            Principal principal) {
        Long patientId = authService.getProfile(principal.getName()).getPatientId();
        return ResponseEntity.ok(chatbotService.chat(patientId, request.getMessage()));
    }

    @GetMapping("/history")
    public ResponseEntity<List<ChatDto.MessageResponse>> getChatHistory(Principal principal) {
        Long patientId = authService.getProfile(principal.getName()).getPatientId();
        return ResponseEntity.ok(chatbotService.getChatHistory(patientId));
    }
}
