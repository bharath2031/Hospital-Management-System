package com.hospital.service;

import com.hospital.dto.PatientDto;
import com.hospital.entity.AuditLog;
import com.hospital.entity.Patient;
import com.hospital.entity.ReminderPreference;
import com.hospital.entity.User;
import com.hospital.exception.ResourceNotFoundException;
import com.hospital.repository.PatientRepository;
import com.hospital.repository.ReminderPreferenceRepository;
import com.hospital.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Patient service — CRUD operations with audit logging on all changes.
 */
@Service
public class PatientService {

    private final PatientRepository patientRepository;
    private final UserRepository userRepository;
    private final ReminderPreferenceRepository reminderPrefRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    public PatientService(PatientRepository patientRepository,
                          UserRepository userRepository,
                          ReminderPreferenceRepository reminderPrefRepository,
                          PasswordEncoder passwordEncoder,
                          AuditLogService auditLogService,
                          ObjectMapper objectMapper) {
        this.patientRepository = patientRepository;
        this.userRepository = userRepository;
        this.reminderPrefRepository = reminderPrefRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditLogService = auditLogService;
        this.objectMapper = objectMapper;
    }

    /** Get all patients */
    public List<PatientDto.Response> getAllPatients() {
        return patientRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    /** Get patient by ID */
    public PatientDto.Response getPatientById(Long id) {
        Patient patient = patientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found: " + id));
        return toResponse(patient);
    }

    /** Get patient by user ID */
    public PatientDto.Response getPatientByUserId(Long userId) {
        Patient patient = patientRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found for user: " + userId));
        return toResponse(patient);
    }

    /** Search patients by name or system ID */
    public List<PatientDto.Response> searchPatients(String query) {
        return patientRepository.searchPatients(query).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    /** Create a new patient record (staff creates the patient) */
    @Transactional
    public PatientDto.Response createPatient(PatientDto.CreateRequest request,
                                             Long staffId, String staffName, String ipAddress) {
        // Create user account with auto-generated system ID
        User user = User.builder()
                .systemId("TEMP") // temporary placeholder
                .passwordHash(passwordEncoder.encode("patient123")) // default password
                .fullName(request.getFullName())
                .phoneNumber(request.getPhoneNumber())
                .role(User.Role.PATIENT)
                .isActive(true)
                .build();
        user = userRepository.save(user);

        // Generate system ID from database ID
        String systemId = "PAT-" + user.getId();
        user.setSystemId(systemId);
        user = userRepository.save(user);

        // Create patient record
        Patient patient = Patient.builder()
                .user(user)
                .dateOfBirth(request.getDateOfBirth())
                .gender(request.getGender() != null ? Patient.Gender.valueOf(request.getGender().toUpperCase()) : null)
                .bloodType(request.getBloodType())
                .address(request.getAddress())
                .emergencyContactName(request.getEmergencyContactName())
                .emergencyContactPhone(request.getEmergencyContactPhone())
                .medicalHistory(request.getMedicalHistory())
                .allergies(request.getAllergies())
                .insuranceNumber(request.getInsuranceNumber())
                .build();
        patient = patientRepository.save(patient);

        // Create default reminder preferences
        ReminderPreference pref = ReminderPreference.builder()
                .patient(patient)
                .advanceNotificationMinutes(30)
                .smsEnabled(true)
                .inAppEnabled(true)
                .build();
        reminderPrefRepository.save(pref);

        // Audit log
        auditLogService.logAction(staffId, staffName, AuditLog.ActionType.CREATE,
                "Patient", patient.getId(), patient.getId(),
                "Created new patient: " + user.getFullName(),
                null, toJson(toResponse(patient)), ipAddress);

        return toResponse(patient);
    }

    /** Update existing patient */
    @Transactional
    public PatientDto.Response updatePatient(Long id, PatientDto.UpdateRequest request,
                                             Long staffId, String staffName, String ipAddress) {
        Patient patient = patientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found: " + id));

        String oldValue = toJson(toResponse(patient));

        // Update user fields
        User user = patient.getUser();
        if (request.getFullName() != null) user.setFullName(request.getFullName());
        if (request.getPhoneNumber() != null) user.setPhoneNumber(request.getPhoneNumber());
        userRepository.save(user);

        // Update patient fields
        if (request.getDateOfBirth() != null) patient.setDateOfBirth(request.getDateOfBirth());
        if (request.getGender() != null) patient.setGender(Patient.Gender.valueOf(request.getGender().toUpperCase()));
        if (request.getBloodType() != null) patient.setBloodType(request.getBloodType());
        if (request.getAddress() != null) patient.setAddress(request.getAddress());
        if (request.getEmergencyContactName() != null) patient.setEmergencyContactName(request.getEmergencyContactName());
        if (request.getEmergencyContactPhone() != null) patient.setEmergencyContactPhone(request.getEmergencyContactPhone());
        if (request.getMedicalHistory() != null) patient.setMedicalHistory(request.getMedicalHistory());
        if (request.getAllergies() != null) patient.setAllergies(request.getAllergies());
        if (request.getInsuranceNumber() != null) patient.setInsuranceNumber(request.getInsuranceNumber());

        patient = patientRepository.save(patient);

        // Audit log
        auditLogService.logAction(staffId, staffName, AuditLog.ActionType.UPDATE,
                "Patient", patient.getId(), patient.getId(),
                "Updated patient: " + user.getFullName(),
                oldValue, toJson(toResponse(patient)), ipAddress);

        return toResponse(patient);
    }

    /** Convert entity to response DTO */
    private PatientDto.Response toResponse(Patient patient) {
        User user = patient.getUser();
        return PatientDto.Response.builder()
                .id(patient.getId())
                .userId(user.getId())
                .systemId(user.getSystemId())
                .fullName(user.getFullName())
                .phoneNumber(user.getPhoneNumber())
                .dateOfBirth(patient.getDateOfBirth())
                .gender(patient.getGender() != null ? patient.getGender().name() : null)
                .bloodType(patient.getBloodType())
                .address(patient.getAddress())
                .emergencyContactName(patient.getEmergencyContactName())
                .emergencyContactPhone(patient.getEmergencyContactPhone())
                .medicalHistory(patient.getMedicalHistory())
                .allergies(patient.getAllergies())
                .insuranceNumber(patient.getInsuranceNumber())
                .createdAt(patient.getCreatedAt())
                .updatedAt(patient.getUpdatedAt())
                .build();
    }

    /** Safely convert object to JSON string */
    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "{}";
        }
    }
}
