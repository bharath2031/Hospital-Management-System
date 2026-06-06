package com.hospital.controller;

import com.hospital.dto.PatientDto;
import com.hospital.security.JwtService;
import com.hospital.service.PatientService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/staff/patients")
@PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'ADMIN')")
public class PatientController {

    private final PatientService patientService;
    private final JwtService jwtService;

    public PatientController(PatientService patientService, JwtService jwtService) {
        this.patientService = patientService;
        this.jwtService = jwtService;
    }

    @GetMapping
    public ResponseEntity<List<PatientDto.Response>> getAllPatients(
            @RequestParam(required = false) String search) {
        if (search != null && !search.trim().isEmpty()) {
            return ResponseEntity.ok(patientService.searchPatients(search.trim()));
        }
        return ResponseEntity.ok(patientService.getAllPatients());
    }

    @GetMapping("/{id}")
    public ResponseEntity<PatientDto.Response> getPatient(@PathVariable Long id) {
        return ResponseEntity.ok(patientService.getPatientById(id));
    }

    @PostMapping
    public ResponseEntity<PatientDto.Response> createPatient(
            @Valid @RequestBody PatientDto.CreateRequest request,
            Principal principal,
            HttpServletRequest httpRequest) {
        Long staffId = getUserIdFromRequest(httpRequest);
        String ipAddress = httpRequest.getRemoteAddr();
        
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(patientService.createPatient(request, staffId, principal.getName(), ipAddress));
    }

    @PutMapping("/{id}")
    public ResponseEntity<PatientDto.Response> updatePatient(
            @PathVariable Long id,
            @Valid @RequestBody PatientDto.UpdateRequest request,
            Principal principal,
            HttpServletRequest httpRequest) {
        Long staffId = getUserIdFromRequest(httpRequest);
        String ipAddress = httpRequest.getRemoteAddr();
        
        return ResponseEntity.ok(patientService.updatePatient(id, request, staffId, principal.getName(), ipAddress));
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
