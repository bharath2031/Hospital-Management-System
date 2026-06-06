package com.hospital.service;

import com.hospital.dto.MedicationDto;
import com.hospital.entity.*;
import com.hospital.exception.ResourceNotFoundException;
import com.hospital.repository.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Medication service — CRUD with automatic reminder generation.
 * When a medication is created or updated, reminders are regenerated.
 */
@Service
public class MedicationService {

    private static final Logger log = LoggerFactory.getLogger(MedicationService.class);

    private final MedicationRepository medicationRepository;
    private final PatientRepository patientRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;
    private final ReminderService reminderService;
    private final ObjectMapper objectMapper;

    public MedicationService(MedicationRepository medicationRepository,
                             PatientRepository patientRepository,
                             UserRepository userRepository,
                             AuditLogService auditLogService,
                             ReminderService reminderService,
                             ObjectMapper objectMapper) {
        this.medicationRepository = medicationRepository;
        this.patientRepository = patientRepository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
        this.reminderService = reminderService;
        this.objectMapper = objectMapper;
    }

    /** Get all medications for a patient */
    public List<MedicationDto.Response> getByPatientId(Long patientId) {
        return medicationRepository.findByPatientIdOrderByCreatedAtDesc(patientId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    /** Get a single medication */
    public MedicationDto.Response getById(Long id) {
        Medication med = medicationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Medication not found: " + id));
        return toResponse(med);
    }

    /** Create a new medication and generate reminders */
    @Transactional
    public MedicationDto.Response create(Long patientId, MedicationDto.CreateRequest request,
                                         Long staffId, String staffName, String ipAddress) {
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found: " + patientId));

        User prescriber = userRepository.findById(staffId).orElse(null);

        Medication medication = Medication.builder()
                .patient(patient)
                .name(request.getName())
                .dosage(request.getDosage())
                .frequency(request.getFrequency())
                .frequencyHours(request.getFrequencyHours() != null ? request.getFrequencyHours() : 24)
                .durationDays(request.getDurationDays())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .prescribedBy(prescriber)
                .status(Medication.MedicationStatus.ACTIVE)
                .notes(request.getNotes())
                .build();
        medication = medicationRepository.save(medication);

        // Generate reminders for this medication
        try {
            reminderService.generateRemindersForMedication(medication);
            log.info("Generated reminders for medication {} (patient {})", medication.getId(), patientId);
        } catch (Exception e) {
            log.error("Failed to generate reminders for medication {}: {}", medication.getId(), e.getMessage());
        }

        // Audit log
        auditLogService.logAction(staffId, staffName, AuditLog.ActionType.CREATE,
                "Medication", medication.getId(), patientId,
                "Created medication: " + medication.getName() + " for patient #" + patientId,
                null, toJson(toResponse(medication)), ipAddress);

        return toResponse(medication);
    }

    /** Update medication and regenerate reminders */
    @Transactional
    public MedicationDto.Response update(Long id, MedicationDto.UpdateRequest request,
                                          Long staffId, String staffName, String ipAddress) {
        Medication medication = medicationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Medication not found: " + id));

        String oldValue = toJson(toResponse(medication));

        if (request.getName() != null) medication.setName(request.getName());
        if (request.getDosage() != null) medication.setDosage(request.getDosage());
        if (request.getFrequency() != null) medication.setFrequency(request.getFrequency());
        if (request.getFrequencyHours() != null) medication.setFrequencyHours(request.getFrequencyHours());
        if (request.getDurationDays() != null) medication.setDurationDays(request.getDurationDays());
        if (request.getStartDate() != null) medication.setStartDate(request.getStartDate());
        if (request.getEndDate() != null) medication.setEndDate(request.getEndDate());
        if (request.getNotes() != null) medication.setNotes(request.getNotes());
        if (request.getStatus() != null) {
            medication.setStatus(Medication.MedicationStatus.valueOf(request.getStatus().toUpperCase()));
        }

        medication = medicationRepository.save(medication);

        // Regenerate reminders if schedule changed
        try {
            reminderService.regenerateRemindersForMedication(medication);
            log.info("Regenerated reminders for medication {}", medication.getId());
        } catch (Exception e) {
            log.error("Failed to regenerate reminders: {}", e.getMessage());
        }

        // Audit log
        auditLogService.logAction(staffId, staffName, AuditLog.ActionType.UPDATE,
                "Medication", medication.getId(), medication.getPatient().getId(),
                "Updated medication: " + medication.getName(),
                oldValue, toJson(toResponse(medication)), ipAddress);

        return toResponse(medication);
    }

    private MedicationDto.Response toResponse(Medication med) {
        return MedicationDto.Response.builder()
                .id(med.getId())
                .patientId(med.getPatient().getId())
                .patientName(med.getPatient().getUser().getFullName())
                .name(med.getName())
                .dosage(med.getDosage())
                .frequency(med.getFrequency())
                .frequencyHours(med.getFrequencyHours())
                .durationDays(med.getDurationDays())
                .startDate(med.getStartDate())
                .endDate(med.getEndDate())
                .prescribedByName(med.getPrescribedBy() != null ? med.getPrescribedBy().getFullName() : null)
                .status(med.getStatus().name())
                .notes(med.getNotes())
                .createdAt(med.getCreatedAt())
                .build();
    }

    private String toJson(Object obj) {
        try { return objectMapper.writeValueAsString(obj); } catch (Exception e) { return "{}"; }
    }
}
