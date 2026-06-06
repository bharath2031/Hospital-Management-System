package com.hospital.controller;

import com.hospital.dto.LabResultDto;
import com.hospital.security.JwtService;
import com.hospital.service.AuthService;
import com.hospital.service.LabResultService;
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
public class LabResultController {

    private final LabResultService labResultService;
    private final AuthService authService;
    private final JwtService jwtService;

    public LabResultController(LabResultService labResultService, AuthService authService, JwtService jwtService) {
        this.labResultService = labResultService;
        this.authService = authService;
        this.jwtService = jwtService;
    }

    // --- STAFF ENDPOINTS ---

    @GetMapping("/staff/patients/{patientId}/lab-results")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'ADMIN')")
    public ResponseEntity<List<LabResultDto.Response>> getPatientLabResults(@PathVariable Long patientId) {
        return ResponseEntity.ok(labResultService.getByPatientId(patientId));
    }

    @PostMapping("/staff/patients/{patientId}/lab-results")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'ADMIN')")
    public ResponseEntity<LabResultDto.Response> createLabResult(
            @PathVariable Long patientId,
            @Valid @RequestBody LabResultDto.CreateRequest request,
            Principal principal,
            HttpServletRequest httpRequest) {
        Long staffId = getUserIdFromRequest(httpRequest);
        String ipAddress = httpRequest.getRemoteAddr();
        
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(labResultService.create(patientId, request, staffId, principal.getName(), ipAddress));
    }

    // --- PATIENT ENDPOINTS ---

    @GetMapping("/patient/lab-results")
    @PreAuthorize("hasRole('PATIENT')")
    public ResponseEntity<List<LabResultDto.Response>> getMyLabResults(Principal principal) {
        Long patientId = authService.getProfile(principal.getName()).getPatientId();
        return ResponseEntity.ok(labResultService.getByPatientId(patientId));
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
