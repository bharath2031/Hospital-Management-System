package com.hospital.controller;

import com.hospital.dto.AppointmentDto;
import com.hospital.security.JwtService;
import com.hospital.service.AppointmentService;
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
public class AppointmentController {

    private final AppointmentService appointmentService;
    private final AuthService authService;
    private final JwtService jwtService;

    public AppointmentController(AppointmentService appointmentService, AuthService authService, JwtService jwtService) {
        this.appointmentService = appointmentService;
        this.authService = authService;
        this.jwtService = jwtService;
    }

    // --- STAFF ENDPOINTS ---

    @GetMapping("/staff/appointments")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'ADMIN')")
    public ResponseEntity<List<AppointmentDto.Response>> getAllAppointments() {
        return ResponseEntity.ok(appointmentService.getAll());
    }

    @GetMapping("/staff/patients/{patientId}/appointments")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'ADMIN')")
    public ResponseEntity<List<AppointmentDto.Response>> getPatientAppointments(@PathVariable Long patientId) {
        return ResponseEntity.ok(appointmentService.getByPatientId(patientId));
    }

    @PostMapping("/staff/appointments")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'ADMIN')")
    public ResponseEntity<AppointmentDto.Response> createAppointment(
            @Valid @RequestBody AppointmentDto.CreateRequest request,
            Principal principal,
            HttpServletRequest httpRequest) {
        Long staffId = getUserIdFromRequest(httpRequest);
        String ipAddress = httpRequest.getRemoteAddr();
        
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(appointmentService.create(request, staffId, principal.getName(), ipAddress));
    }

    @PutMapping("/staff/appointments/{id}")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'ADMIN')")
    public ResponseEntity<AppointmentDto.Response> updateAppointment(
            @PathVariable Long id,
            @Valid @RequestBody AppointmentDto.UpdateRequest request,
            Principal principal,
            HttpServletRequest httpRequest) {
        Long staffId = getUserIdFromRequest(httpRequest);
        String ipAddress = httpRequest.getRemoteAddr();
        
        return ResponseEntity.ok(appointmentService.update(id, request, staffId, principal.getName(), ipAddress));
    }

    // --- PATIENT ENDPOINTS ---

    @GetMapping("/patient/appointments")
    @PreAuthorize("hasRole('PATIENT')")
    public ResponseEntity<List<AppointmentDto.Response>> getMyAppointments(Principal principal) {
        Long patientId = authService.getProfile(principal.getName()).getPatientId();
        return ResponseEntity.ok(appointmentService.getByPatientId(patientId));
    }

    @PostMapping("/patient/appointments/request")
    @PreAuthorize("hasRole('PATIENT')")
    public ResponseEntity<AppointmentDto.Response> requestAppointment(
            @Valid @RequestBody AppointmentDto.PatientRequest request,
            Principal principal) {
        Long patientId = authService.getProfile(principal.getName()).getPatientId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(appointmentService.requestAppointment(patientId, request));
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
