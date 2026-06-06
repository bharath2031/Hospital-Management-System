package com.hospital.service;

import com.hospital.entity.MedicationReminder;
import com.hospital.entity.ReminderPreference;
import com.hospital.repository.MedicationReminderRepository;
import com.hospital.repository.ReminderPreferenceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * Scheduled task that processes medication reminders:
 * 1. Finds upcoming reminders within the advance notification window
 * 2. Sends SMS via Twilio for each due reminder
 * 3. Marks overdue reminders as MISSED
 */
@Service
public class ReminderSchedulerService {

    private static final Logger log = LoggerFactory.getLogger(ReminderSchedulerService.class);

    private final ReminderService reminderService;
    private final SmsService smsService;
    private final ReminderPreferenceRepository preferenceRepository;
    private final MedicationReminderRepository reminderRepository;

    @Value("${reminder.scheduler.enabled:true}")
    private boolean schedulerEnabled;

    public ReminderSchedulerService(ReminderService reminderService,
                                     SmsService smsService,
                                     ReminderPreferenceRepository preferenceRepository,
                                     MedicationReminderRepository reminderRepository) {
        this.reminderService = reminderService;
        this.smsService = smsService;
        this.preferenceRepository = preferenceRepository;
        this.reminderRepository = reminderRepository;
    }

    /**
     * Runs every minute — processes pending reminders.
     * Checks advance notification window and sends SMS if enabled.
     */
    @Scheduled(cron = "${reminder.scheduler.cron}")
    public void processReminders() {
        if (!schedulerEnabled) return;

        try {
            // 1. Send SMS for upcoming reminders
            List<MedicationReminder> dueReminders = reminderService.findRemindersForSmsDispatch();
            for (MedicationReminder reminder : dueReminders) {
                processReminderSms(reminder);
            }

            // 2. Mark overdue reminders as missed
            List<MedicationReminder> overdue = reminderService.findOverdueReminders();
            for (MedicationReminder reminder : overdue) {
                reminder.setStatus(MedicationReminder.ReminderStatus.MISSED);
                reminderRepository.save(reminder);
            }

            if (!dueReminders.isEmpty() || !overdue.isEmpty()) {
                log.debug("Processed {} SMS reminders, {} marked as missed",
                        dueReminders.size(), overdue.size());
            }
        } catch (Exception e) {
            log.error("Error processing reminders: {}", e.getMessage());
        }
    }

    /** Send SMS for a single reminder */
    private void processReminderSms(MedicationReminder reminder) {
        try {
            // Check patient SMS preferences
            ReminderPreference prefs = preferenceRepository
                    .findByPatientId(reminder.getPatient().getId())
                    .orElse(null);

            if (prefs != null && !prefs.getSmsEnabled()) {
                return; // SMS disabled for this patient
            }

            // Check quiet hours
            if (prefs != null && isInQuietHours(prefs)) {
                return;
            }

            // Check advance notification window
            LocalDateTime notifyTime = reminder.getScheduledTime()
                    .minusMinutes(reminder.getAdvanceMinutes());
            if (LocalDateTime.now().isBefore(notifyTime)) {
                return; // Not yet time to notify
            }

            String phoneNumber = reminder.getPhoneNumber();
            if (phoneNumber == null || phoneNumber.isEmpty()) {
                return;
            }

            String message = String.format(
                    "💊 Medication Reminder: Time to take %s (%s). Scheduled for %s. " +
                    "- Hospital Management System",
                    reminder.getMedication().getName(),
                    reminder.getMedication().getDosage(),
                    reminder.getScheduledTime().toLocalTime().toString()
            );

            smsService.sendSms(phoneNumber, message);

            // Mark as SMS sent
            reminder.setSmsSent(true);
            reminder.setSmsSentAt(LocalDateTime.now());
            reminderRepository.save(reminder);

            log.info("SMS sent for reminder {} to {}", reminder.getId(), phoneNumber);

        } catch (Exception e) {
            log.error("Failed to send SMS for reminder {}: {}", reminder.getId(), e.getMessage());
        }
    }

    /** Check if current time falls within patient's quiet hours */
    private boolean isInQuietHours(ReminderPreference prefs) {
        if (prefs.getQuietHoursStart() == null || prefs.getQuietHoursEnd() == null) {
            return false;
        }
        LocalTime now = LocalTime.now();
        LocalTime start = prefs.getQuietHoursStart();
        LocalTime end = prefs.getQuietHoursEnd();

        if (start.isBefore(end)) {
            return now.isAfter(start) && now.isBefore(end);
        } else {
            // Quiet hours span midnight (e.g., 22:00 - 07:00)
            return now.isAfter(start) || now.isBefore(end);
        }
    }
}
