package com.hospital.controller;

import com.hospital.dto.MedicationDto;
import com.hospital.security.JwtService;
import com.hospital.service.MedicationService;
import com.hospital.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api")
public class MedicationController {

    private final MedicationService medicationService;
    private final AuthService authService;
    private final JwtService jwtService;

    public MedicationController(MedicationService medicationService, AuthService authService, JwtService jwtService) {
        this.medicationService = medicationService;
        this.authService = authService;
        this.jwtService = jwtService;
    }

    // --- STAFF ENDPOINTS ---

    @GetMapping("/staff/patients/{patientId}/medications")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'ADMIN')")
    public ResponseEntity<List<MedicationDto.Response>> getPatientMedications(
            @PathVariable Long patientId) {
        return ResponseEntity.ok(medicationService.getByPatientId(patientId));
    }

    @PostMapping("/staff/patients/{patientId}/medications")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'ADMIN')")
    public ResponseEntity<MedicationDto.Response> createMedication(
            @PathVariable Long patientId,
            @Valid @RequestBody MedicationDto.CreateRequest request,
            Principal principal,
            HttpServletRequest httpRequest) {
        Long staffId = getUserIdFromRequest(httpRequest);
        String ipAddress = httpRequest.getRemoteAddr();
        
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(medicationService.create(patientId, request, staffId, principal.getName(), ipAddress));
    }

    @PutMapping("/staff/medications/{id}")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'ADMIN')")
    public ResponseEntity<MedicationDto.Response> updateMedication(
            @PathVariable Long id,
            @Valid @RequestBody MedicationDto.UpdateRequest request,
            Principal principal,
            HttpServletRequest httpRequest) {
        Long staffId = getUserIdFromRequest(httpRequest);
        String ipAddress = httpRequest.getRemoteAddr();
        
        return ResponseEntity.ok(medicationService.update(id, request, staffId, principal.getName(), ipAddress));
    }

    // --- PATIENT ENDPOINTS ---

    @GetMapping("/patient/medications")
    @PreAuthorize("hasRole('PATIENT')")
    public ResponseEntity<List<MedicationDto.Response>> getMyMedications(Principal principal) {
        Long patientId = authService.getProfile(principal.getName()).getPatientId();
        return ResponseEntity.ok(medicationService.getByPatientId(patientId));
    }

    private Long getUserIdFromRequest(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            return jwtService.extractUserId(token);
        }
        return null;
    }
}
