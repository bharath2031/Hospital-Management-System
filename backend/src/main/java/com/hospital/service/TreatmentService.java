package com.hospital.service;

import com.hospital.dto.TreatmentDto;
import com.hospital.entity.*;
import com.hospital.exception.ResourceNotFoundException;
import com.hospital.repository.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Treatment service — CRUD with audit logging.
 * Creating/updating treatments triggers reminder regeneration for related medications.
 */
@Service
public class TreatmentService {

    private final TreatmentRepository treatmentRepository;
    private final PatientRepository patientRepository;
    private final UserRepository userRepository;
    private final MedicationRepository medicationRepository;
    private final AuditLogService auditLogService;
    private final ReminderService reminderService;
    private final ObjectMapper objectMapper;

    public TreatmentService(TreatmentRepository treatmentRepository,
                            PatientRepository patientRepository,
                            UserRepository userRepository,
                            MedicationRepository medicationRepository,
                            AuditLogService auditLogService,
                            ReminderService reminderService,
                            ObjectMapper objectMapper) {
        this.treatmentRepository = treatmentRepository;
        this.patientRepository = patientRepository;
        this.userRepository = userRepository;
        this.medicationRepository = medicationRepository;
        this.auditLogService = auditLogService;
        this.reminderService = reminderService;
        this.objectMapper = objectMapper;
    }

    public List<TreatmentDto.Response> getByPatientId(Long patientId) {
        return treatmentRepository.findByPatientIdOrderByCreatedAtDesc(patientId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public TreatmentDto.Response getById(Long id) {
        Treatment t = treatmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Treatment not found: " + id));
        return toResponse(t);
    }

    @Transactional
    public TreatmentDto.Response create(Long patientId, TreatmentDto.CreateRequest request,
                                         Long staffId, String staffName, String ipAddress) {
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found: " + patientId));
        User prescriber = userRepository.findById(staffId).orElse(null);

        Treatment treatment = Treatment.builder()
                .patient(patient)
                .diagnosis(request.getDiagnosis())
                .treatmentPlan(request.getTreatmentPlan())
                .doctorNotes(request.getDoctorNotes())
                .prescribedBy(prescriber)
                .status(Treatment.TreatmentStatus.ACTIVE)
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .build();
        treatment = treatmentRepository.save(treatment);

        // Trigger reminder regeneration for active medications when diagnosis is updated
        regeneratePatientReminders(patientId);

        auditLogService.logAction(staffId, staffName, AuditLog.ActionType.CREATE,
                "Treatment", treatment.getId(), patientId,
                "Created treatment with diagnosis: " + treatment.getDiagnosis(),
                null, toJson(toResponse(treatment)), ipAddress);

        return toResponse(treatment);
    }

    @Transactional
    public TreatmentDto.Response update(Long id, TreatmentDto.UpdateRequest request,
                                         Long staffId, String staffName, String ipAddress) {
        Treatment treatment = treatmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Treatment not found: " + id));

        String oldValue = toJson(toResponse(treatment));

        if (request.getDiagnosis() != null) treatment.setDiagnosis(request.getDiagnosis());
        if (request.getTreatmentPlan() != null) treatment.setTreatmentPlan(request.getTreatmentPlan());
        if (request.getDoctorNotes() != null) treatment.setDoctorNotes(request.getDoctorNotes());
        if (request.getStartDate() != null) treatment.setStartDate(request.getStartDate());
        if (request.getEndDate() != null) treatment.setEndDate(request.getEndDate());
        if (request.getStatus() != null) {
            treatment.setStatus(Treatment.TreatmentStatus.valueOf(request.getStatus().toUpperCase()));
        }

        treatment = treatmentRepository.save(treatment);

        // Regenerate reminders when treatment/diagnosis updated
        regeneratePatientReminders(treatment.getPatient().getId());

        auditLogService.logAction(staffId, staffName, AuditLog.ActionType.UPDATE,
                "Treatment", treatment.getId(), treatment.getPatient().getId(),
                "Updated treatment: " + treatment.getDiagnosis(),
                oldValue, toJson(toResponse(treatment)), ipAddress);

        return toResponse(treatment);
    }

    /** Regenerate reminders for all active medications of a patient */
    private void regeneratePatientReminders(Long patientId) {
        List<Medication> activeMeds = medicationRepository
                .findByPatientIdAndStatus(patientId, Medication.MedicationStatus.ACTIVE);
        for (Medication med : activeMeds) {
            try {
                reminderService.regenerateRemindersForMedication(med);
            } catch (Exception e) {
                // Log but don't fail the treatment operation
            }
        }
    }

    private TreatmentDto.Response toResponse(Treatment t) {
        return TreatmentDto.Response.builder()
                .id(t.getId())
                .patientId(t.getPatient().getId())
                .patientName(t.getPatient().getUser().getFullName())
                .diagnosis(t.getDiagnosis())
                .treatmentPlan(t.getTreatmentPlan())
                .doctorNotes(t.getDoctorNotes())
                .prescribedByName(t.getPrescribedBy() != null ? t.getPrescribedBy().getFullName() : null)
                .status(t.getStatus().name())
                .startDate(t.getStartDate())
                .endDate(t.getEndDate())
                .createdAt(t.getCreatedAt())
                .build();
    }

    private String toJson(Object obj) {
        try { return objectMapper.writeValueAsString(obj); } catch (Exception e) { return "{}"; }
    }
}
