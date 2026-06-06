package com.hospital.service;

import com.hospital.dto.AppointmentDto;
import com.hospital.entity.*;
import com.hospital.exception.ResourceNotFoundException;
import com.hospital.repository.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    public AppointmentService(AppointmentRepository appointmentRepository,
                              PatientRepository patientRepository,
                              UserRepository userRepository,
                              AuditLogService auditLogService,
                              ObjectMapper objectMapper) {
        this.appointmentRepository = appointmentRepository;
        this.patientRepository = patientRepository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
        this.objectMapper = objectMapper;
    }

    public List<AppointmentDto.Response> getAll() {
        return appointmentRepository.findAll().stream()
                .map(this::toResponse).collect(Collectors.toList());
    }

    public List<AppointmentDto.Response> getByPatientId(Long patientId) {
        return appointmentRepository.findByPatientIdOrderByAppointmentDateDesc(patientId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Transactional
    public AppointmentDto.Response create(AppointmentDto.CreateRequest request,
                                           Long staffId, String staffName, String ipAddress) {
        Patient patient = patientRepository.findById(request.getPatientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));
        User doctor = request.getDoctorId() != null ?
                userRepository.findById(request.getDoctorId()).orElse(null) : null;

        Appointment appointment = Appointment.builder()
                .patient(patient)
                .doctor(doctor)
                .appointmentDate(request.getAppointmentDate())
                .type(request.getType() != null ? request.getType() : "GENERAL")
                .status(Appointment.AppointmentStatus.SCHEDULED)
                .notes(request.getNotes())
                .build();
        appointment = appointmentRepository.save(appointment);

        auditLogService.logAction(staffId, staffName, AuditLog.ActionType.CREATE,
                "Appointment", appointment.getId(), patient.getId(),
                "Created appointment for patient: " + patient.getUser().getFullName(),
                null, toJson(toResponse(appointment)), ipAddress);

        return toResponse(appointment);
    }

    /** Patient requests an appointment */
    @Transactional
    public AppointmentDto.Response requestAppointment(Long patientId, AppointmentDto.PatientRequest request) {
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));

        Appointment appointment = Appointment.builder()
                .patient(patient)
                .appointmentDate(request.getAppointmentDate())
                .type(request.getType() != null ? request.getType() : "GENERAL")
                .status(Appointment.AppointmentStatus.REQUESTED)
                .notes(request.getNotes())
                .build();
        appointment = appointmentRepository.save(appointment);
        return toResponse(appointment);
    }

    @Transactional
    public AppointmentDto.Response update(Long id, AppointmentDto.UpdateRequest request,
                                           Long staffId, String staffName, String ipAddress) {
        Appointment appointment = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found: " + id));

        String oldValue = toJson(toResponse(appointment));

        if (request.getAppointmentDate() != null) appointment.setAppointmentDate(request.getAppointmentDate());
        if (request.getType() != null) appointment.setType(request.getType());
        if (request.getNotes() != null) appointment.setNotes(request.getNotes());
        if (request.getStatus() != null) {
            appointment.setStatus(Appointment.AppointmentStatus.valueOf(request.getStatus().toUpperCase()));
        }
        if (request.getDoctorId() != null) {
            User doctor = userRepository.findById(request.getDoctorId()).orElse(null);
            appointment.setDoctor(doctor);
        }

        appointment = appointmentRepository.save(appointment);

        auditLogService.logAction(staffId, staffName, AuditLog.ActionType.UPDATE,
                "Appointment", appointment.getId(), appointment.getPatient().getId(),
                "Updated appointment #" + appointment.getId(),
                oldValue, toJson(toResponse(appointment)), ipAddress);

        return toResponse(appointment);
    }

    private AppointmentDto.Response toResponse(Appointment a) {
        return AppointmentDto.Response.builder()
                .id(a.getId())
                .patientId(a.getPatient().getId())
                .patientName(a.getPatient().getUser().getFullName())
                .doctorId(a.getDoctor() != null ? a.getDoctor().getId() : null)
                .doctorName(a.getDoctor() != null ? a.getDoctor().getFullName() : null)
                .appointmentDate(a.getAppointmentDate())
                .type(a.getType())
                .status(a.getStatus().name())
                .notes(a.getNotes())
                .createdAt(a.getCreatedAt())
                .build();
    }

    private String toJson(Object obj) {
        try { return objectMapper.writeValueAsString(obj); } catch (Exception e) { return "{}"; }
    }
}
