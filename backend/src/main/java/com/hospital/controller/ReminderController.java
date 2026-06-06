package com.hospital.controller;

import com.hospital.dto.ReminderDto;
import com.hospital.service.AuthService;
import com.hospital.service.ReminderService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/patient/reminders")
@PreAuthorize("hasRole('PATIENT')")
public class ReminderController {

    private final ReminderService reminderService;
    private final AuthService authService;

    public ReminderController(ReminderService reminderService, AuthService authService) {
        this.reminderService = reminderService;
        this.authService = authService;
    }

    @GetMapping
    public ResponseEntity<List<ReminderDto.Response>> getUpcomingReminders(Principal principal) {
        Long patientId = authService.getProfile(principal.getName()).getPatientId();
        return ResponseEntity.ok(reminderService.getUpcomingReminders(patientId));
    }

    @GetMapping("/history")
    public ResponseEntity<List<ReminderDto.Response>> getReminderHistory(Principal principal) {
        Long patientId = authService.getProfile(principal.getName()).getPatientId();
        return ResponseEntity.ok(reminderService.getReminderHistory(patientId));
    }

    @PutMapping("/{id}/taken")
    public ResponseEntity<ReminderDto.Response> markAsTaken(@PathVariable Long id) {
        return ResponseEntity.ok(reminderService.markAsTaken(id));
    }

    @PutMapping("/{id}/snooze")
    public ResponseEntity<ReminderDto.Response> snoozeReminder(@PathVariable Long id) {
        return ResponseEntity.ok(reminderService.snoozeReminder(id));
    }

    @GetMapping("/preferences")
    public ResponseEntity<ReminderDto.PreferenceResponse> getPreferences(Principal principal) {
        Long patientId = authService.getProfile(principal.getName()).getPatientId();
        return ResponseEntity.ok(reminderService.getPreferences(patientId));
    }

    @PutMapping("/preferences")
    public ResponseEntity<ReminderDto.PreferenceResponse> updatePreferences(
            @Valid @RequestBody ReminderDto.PreferenceRequest request,
            Principal principal) {
        Long patientId = authService.getProfile(principal.getName()).getPatientId();
        return ResponseEntity.ok(reminderService.updatePreferences(patientId, request));
    }
}
