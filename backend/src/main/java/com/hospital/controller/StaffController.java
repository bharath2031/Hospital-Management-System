package com.hospital.controller;

import com.hospital.service.StaffService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/staff")
public class StaffController {

    private final StaffService staffService;

    public StaffController(StaffService staffService) {
        this.staffService = staffService;
    }

    @PutMapping("/{systemId}/availability")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE') and #systemId == authentication.name")
    public ResponseEntity<Void> updateAvailability(
            @PathVariable String systemId,
            @RequestBody Map<String, Boolean> request) {
        
        staffService.updateAvailability(systemId, request.get("isAvailable"));
        return ResponseEntity.ok().build();
    }
}
