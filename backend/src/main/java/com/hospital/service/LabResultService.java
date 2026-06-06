package com.hospital.service;

import com.hospital.dto.LabResultDto;
import com.hospital.entity.*;
import com.hospital.exception.ResourceNotFoundException;
import com.hospital.repository.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class LabResultService {

    private final LabResultRepository labResultRepository;
    private final PatientRepository patientRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    public LabResultService(LabResultRepository labResultRepository,
                            PatientRepository patientRepository,
                            UserRepository userRepository,
                            AuditLogService auditLogService,
                            ObjectMapper objectMapper) {
        this.labResultRepository = labResultRepository;
        this.patientRepository = patientRepository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
        this.objectMapper = objectMapper;
    }

    public List<LabResultDto.Response> getByPatientId(Long patientId) {
        return labResultRepository.findByPatientIdOrderByTestDateDesc(patientId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Transactional
    public LabResultDto.Response create(Long patientId, LabResultDto.CreateRequest request,
                                         Long staffId, String staffName, String ipAddress) {
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found: " + patientId));
        User orderedBy = userRepository.findById(staffId).orElse(null);

        LabResult result = LabResult.builder()
                .patient(patient)
                .testName(request.getTestName())
                .result(request.getResult())
                .unit(request.getUnit())
                .referenceRange(request.getReferenceRange())
                .testDate(request.getTestDate())
                .orderedBy(orderedBy)
                .status(LabResult.LabStatus.PENDING)
                .notes(request.getNotes())
                .build();
        result = labResultRepository.save(result);

        auditLogService.logAction(staffId, staffName, AuditLog.ActionType.CREATE,
                "LabResult", result.getId(), patientId,
                "Created lab result: " + result.getTestName(),
                null, toJson(toResponse(result)), ipAddress);

        return toResponse(result);
    }

    private LabResultDto.Response toResponse(LabResult r) {
        return LabResultDto.Response.builder()
                .id(r.getId())
                .patientId(r.getPatient().getId())
                .patientName(r.getPatient().getUser().getFullName())
                .testName(r.getTestName())
                .result(r.getResult())
                .unit(r.getUnit())
                .referenceRange(r.getReferenceRange())
                .testDate(r.getTestDate())
                .orderedByName(r.getOrderedBy() != null ? r.getOrderedBy().getFullName() : null)
                .status(r.getStatus().name())
                .notes(r.getNotes())
                .createdAt(r.getCreatedAt())
                .build();
    }

    private String toJson(Object obj) {
        try { return objectMapper.writeValueAsString(obj); } catch (Exception e) { return "{}"; }
    }
}
