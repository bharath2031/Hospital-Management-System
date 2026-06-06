package com.hospital.controller;

import com.hospital.dto.TreatmentDto;
import com.hospital.security.JwtService;
import com.hospital.service.AuthService;
import com.hospital.service.TreatmentService;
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
public class TreatmentController {

    private final TreatmentService treatmentService;
    private final AuthService authService;
    private final JwtService jwtService;

    public TreatmentController(TreatmentService treatmentService, AuthService authService, JwtService jwtService) {
        this.treatmentService = treatmentService;
        this.authService = authService;
        this.jwtService = jwtService;
    }

    // --- STAFF ENDPOINTS ---

    @GetMapping("/staff/patients/{patientId}/treatments")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'ADMIN')")
    public ResponseEntity<List<TreatmentDto.Response>> getPatientTreatments(@PathVariable Long patientId) {
        return ResponseEntity.ok(treatmentService.getByPatientId(patientId));
    }

    @PostMapping("/staff/patients/{patientId}/treatments")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'ADMIN')")
    public ResponseEntity<TreatmentDto.Response> createTreatment(
            @PathVariable Long patientId,
            @Valid @RequestBody TreatmentDto.CreateRequest request,
            Principal principal,
            HttpServletRequest httpRequest) {
        Long staffId = getUserIdFromRequest(httpRequest);
        String ipAddress = httpRequest.getRemoteAddr();
        
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(treatmentService.create(patientId, request, staffId, principal.getName(), ipAddress));
    }

    @PutMapping("/staff/treatments/{id}")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'ADMIN')")
    public ResponseEntity<TreatmentDto.Response> updateTreatment(
            @PathVariable Long id,
            @Valid @RequestBody TreatmentDto.UpdateRequest request,
            Principal principal,
            HttpServletRequest httpRequest) {
        Long staffId = getUserIdFromRequest(httpRequest);
        String ipAddress = httpRequest.getRemoteAddr();
        
        return ResponseEntity.ok(treatmentService.update(id, request, staffId, principal.getName(), ipAddress));
    }

    // --- PATIENT ENDPOINTS ---

    @GetMapping("/patient/treatments")
    @PreAuthorize("hasRole('PATIENT')")
    public ResponseEntity<List<TreatmentDto.Response>> getMyTreatments(Principal principal) {
        Long patientId = authService.getProfile(principal.getName()).getPatientId();
        return ResponseEntity.ok(treatmentService.getByPatientId(patientId));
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
