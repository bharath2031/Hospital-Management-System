package com.hospital.controller;

import com.hospital.service.SmsService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/sms")
@PreAuthorize("hasRole('ADMIN')")
public class SmsController {

    private final SmsService smsService;

    public SmsController(SmsService smsService) {
        this.smsService = smsService;
    }

    @PostMapping("/test")
    public ResponseEntity<?> testSms(@RequestBody Map<String, String> request) {
        String to = request.get("to");
        String message = request.get("message");
        
        if (to == null || message == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "'to' and 'message' are required"));
        }
        
        smsService.sendSms(to, message);
        return ResponseEntity.ok(Map.of("status", "success", "message", "SMS test triggered"));
    }
}
