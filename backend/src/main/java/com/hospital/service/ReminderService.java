package com.hospital.service;

import com.hospital.dto.ReminderDto;
import com.hospital.entity.*;
import com.hospital.exception.ResourceNotFoundException;
import com.hospital.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Reminder Service — generates, manages, and tracks medication reminders.
 * 
 * Reminder generation logic:
 * 1. Based on medication frequency_hours, calculate dose times per day
 * 2. Generate reminder entries from start_date to end_date (or 30 days if no end)
 * 3. Apply patient's advance notification preference
 * 4. Store patient phone number for SMS delivery
 */
@Service
public class ReminderService {

    private static final Logger log = LoggerFactory.getLogger(ReminderService.class);
    private static final int DEFAULT_GENERATION_DAYS = 7; // Generate reminders for next 7 days

    private final MedicationReminderRepository reminderRepository;
    private final ReminderPreferenceRepository preferenceRepository;
    private final PatientRepository patientRepository;

    public ReminderService(MedicationReminderRepository reminderRepository,
                           ReminderPreferenceRepository preferenceRepository,
                           PatientRepository patientRepository) {
        this.reminderRepository = reminderRepository;
        this.preferenceRepository = preferenceRepository;
        this.patientRepository = patientRepository;
    }

    /**
     * Generate reminders for a new medication.
     * Creates reminder entries based on frequency_hours from start date.
     */
    @Transactional
    public void generateRemindersForMedication(Medication medication) {
        Patient patient = medication.getPatient();
        ReminderPreference prefs = preferenceRepository.findByPatientId(patient.getId())
                .orElse(ReminderPreference.builder()
                        .advanceNotificationMinutes(30)
                        .smsEnabled(true)
                        .inAppEnabled(true)
                        .build());

        String phoneNumber = patient.getUser().getPhoneNumber();
        int advanceMinutes = prefs.getAdvanceNotificationMinutes();
        int frequencyHours = medication.getFrequencyHours();

        // Calculate end date for reminder generation
        LocalDate startDate = medication.getStartDate();
        if (startDate.isBefore(LocalDate.now())) {
            startDate = LocalDate.now();
        }
        LocalDate endDate = medication.getEndDate();
        if (endDate == null) {
            endDate = startDate.plusDays(DEFAULT_GENERATION_DAYS);
        }
        if (endDate.isAfter(startDate.plusDays(DEFAULT_GENERATION_DAYS))) {
            endDate = startDate.plusDays(DEFAULT_GENERATION_DAYS);
        }

        List<MedicationReminder> reminders = new ArrayList<>();

        // Generate dose times for each day
        LocalDate currentDate = startDate;
        while (!currentDate.isAfter(endDate)) {
            // Calculate dose times based on frequency hours
            // Start at 8:00 AM and space doses by frequency_hours
            LocalTime doseTime = LocalTime.of(8, 0);
            int dosesPerDay = Math.max(1, 24 / frequencyHours);

            for (int dose = 0; dose < dosesPerDay; dose++) {
                LocalDateTime scheduledTime = LocalDateTime.of(currentDate, doseTime);

                // Only create future reminders
                if (scheduledTime.isAfter(LocalDateTime.now())) {
                    MedicationReminder reminder = MedicationReminder.builder()
                            .medication(medication)
                            .patient(patient)
                            .scheduledTime(scheduledTime)
                            .advanceMinutes(advanceMinutes)
                            .status(MedicationReminder.ReminderStatus.PENDING)
                            .phoneNumber(phoneNumber)
                            .smsSent(false)
                            .build();
                    reminders.add(reminder);
                }

                doseTime = doseTime.plusHours(frequencyHours);
                if (doseTime.getHour() < 8) break; // Don't schedule past midnight wrap
            }
            currentDate = currentDate.plusDays(1);
        }

        if (!reminders.isEmpty()) {
            reminderRepository.saveAll(reminders);
            log.info("Generated {} reminders for medication {} (patient {})",
                    reminders.size(), medication.getName(), patient.getId());
        }
    }

    /**
     * Regenerate reminders when medication is updated — deletes future pending reminders
     * and creates new ones based on updated schedule.
     */
    @Transactional
    public void regenerateRemindersForMedication(Medication medication) {
        // Delete only future pending reminders
        List<MedicationReminder> existing = reminderRepository.findByMedicationId(medication.getId());
        List<MedicationReminder> toDelete = existing.stream()
                .filter(r -> r.getStatus() == MedicationReminder.ReminderStatus.PENDING
                        && r.getScheduledTime().isAfter(LocalDateTime.now()))
                .collect(Collectors.toList());
        reminderRepository.deleteAll(toDelete);

        // Regenerate if medication is still active
        if (medication.getStatus() == Medication.MedicationStatus.ACTIVE) {
            generateRemindersForMedication(medication);
        }
    }

    /** Get upcoming reminders for a patient (next 24 hours) */
    public List<ReminderDto.Response> getUpcomingReminders(Long patientId) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime end = now.plusHours(24);
        return reminderRepository.findUpcomingReminders(patientId, now.minusHours(2), end)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    /** Get all reminders for a patient (history) */
    public List<ReminderDto.Response> getReminderHistory(Long patientId) {
        return reminderRepository.findByPatientIdOrderByScheduledTimeDesc(patientId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    /** Mark a reminder as taken */
    @Transactional
    public ReminderDto.Response markAsTaken(Long reminderId) {
        MedicationReminder reminder = reminderRepository.findById(reminderId)
                .orElseThrow(() -> new ResourceNotFoundException("Reminder not found: " + reminderId));
        reminder.setStatus(MedicationReminder.ReminderStatus.TAKEN);
        reminder.setTakenAt(LocalDateTime.now());
        reminder = reminderRepository.save(reminder);
        return toResponse(reminder);
    }

    /** Snooze a reminder (reschedule 15 minutes later) */
    @Transactional
    public ReminderDto.Response snoozeReminder(Long reminderId) {
        MedicationReminder reminder = reminderRepository.findById(reminderId)
                .orElseThrow(() -> new ResourceNotFoundException("Reminder not found: " + reminderId));
        reminder.setStatus(MedicationReminder.ReminderStatus.SNOOZED);
        reminder.setScheduledTime(reminder.getScheduledTime().plusMinutes(15));
        reminder = reminderRepository.save(reminder);
        return toResponse(reminder);
    }

    /** Get patient reminder preferences */
    public ReminderDto.PreferenceResponse getPreferences(Long patientId) {
        ReminderPreference pref = preferenceRepository.findByPatientId(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Preferences not found for patient: " + patientId));
        return ReminderDto.PreferenceResponse.builder()
                .id(pref.getId())
                .advanceNotificationMinutes(pref.getAdvanceNotificationMinutes())
                .smsEnabled(pref.getSmsEnabled())
                .inAppEnabled(pref.getInAppEnabled())
                .quietHoursStart(pref.getQuietHoursStart())
                .quietHoursEnd(pref.getQuietHoursEnd())
                .build();
    }

    /** Update patient reminder preferences */
    @Transactional
    public ReminderDto.PreferenceResponse updatePreferences(Long patientId, ReminderDto.PreferenceRequest request) {
        ReminderPreference pref = preferenceRepository.findByPatientId(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Preferences not found for patient: " + patientId));

        if (request.getAdvanceNotificationMinutes() != null)
            pref.setAdvanceNotificationMinutes(request.getAdvanceNotificationMinutes());
        if (request.getSmsEnabled() != null) pref.setSmsEnabled(request.getSmsEnabled());
        if (request.getInAppEnabled() != null) pref.setInAppEnabled(request.getInAppEnabled());
        if (request.getQuietHoursStart() != null) pref.setQuietHoursStart(request.getQuietHoursStart());
        if (request.getQuietHoursEnd() != null) pref.setQuietHoursEnd(request.getQuietHoursEnd());

        pref = preferenceRepository.save(pref);

        return ReminderDto.PreferenceResponse.builder()
                .id(pref.getId())
                .advanceNotificationMinutes(pref.getAdvanceNotificationMinutes())
                .smsEnabled(pref.getSmsEnabled())
                .inAppEnabled(pref.getInAppEnabled())
                .quietHoursStart(pref.getQuietHoursStart())
                .quietHoursEnd(pref.getQuietHoursEnd())
                .build();
    }

    /** Find reminders that need SMS sending within the advance notification window */
    public List<MedicationReminder> findRemindersForSmsDispatch() {
        LocalDateTime now = LocalDateTime.now();
        // Find reminders scheduled in the next 60 minutes that haven't had SMS sent
        LocalDateTime cutoff = now.plusMinutes(60);
        return reminderRepository.findPendingRemindersForSms(now.minusMinutes(5), cutoff);
    }

    /** Find overdue reminders to mark as missed */
    public List<MedicationReminder> findOverdueReminders() {
        return reminderRepository.findOverdueReminders(LocalDateTime.now().minusHours(2));
    }

    private ReminderDto.Response toResponse(MedicationReminder r) {
        return ReminderDto.Response.builder()
                .id(r.getId())
                .medicationId(r.getMedication().getId())
                .medicationName(r.getMedication().getName())
                .dosage(r.getMedication().getDosage())
                .scheduledTime(r.getScheduledTime())
                .advanceMinutes(r.getAdvanceMinutes())
                .status(r.getStatus().name())
                .takenAt(r.getTakenAt())
                .smsSent(r.getSmsSent())
                .build();
    }
}
