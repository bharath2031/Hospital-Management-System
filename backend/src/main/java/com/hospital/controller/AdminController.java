package com.hospital.controller;

import com.hospital.dto.StaffDto;
import com.hospital.service.AdminService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @PostMapping("/staff")
    public ResponseEntity<StaffDto.StaffResponse> createStaff(@Valid @RequestBody StaffDto.CreateStaffRequest request) {
        return new ResponseEntity<>(adminService.createStaff(request), HttpStatus.CREATED);
    }

    @GetMapping("/staff")
    public ResponseEntity<List<StaffDto.StaffResponse>> getAllStaff() {
        return ResponseEntity.ok(adminService.getAllStaff());
    }
}
