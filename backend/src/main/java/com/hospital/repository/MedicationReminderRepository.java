package com.hospital.repository;

import com.hospital.entity.MedicationReminder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface MedicationReminderRepository extends JpaRepository<MedicationReminder, Long> {
    
    List<MedicationReminder> findByPatientIdAndStatusOrderByScheduledTimeAsc(
            Long patientId, MedicationReminder.ReminderStatus status);
    
    List<MedicationReminder> findByPatientIdOrderByScheduledTimeDesc(Long patientId);
    
    /** Find reminders that need SMS sending — due within advance window and not yet sent */
    @Query("SELECT r FROM MedicationReminder r WHERE r.status = 'PENDING' " +
           "AND r.smsSent = false " +
           "AND r.scheduledTime <= :cutoffTime " +
           "AND r.scheduledTime >= :now")
    List<MedicationReminder> findPendingRemindersForSms(
            @Param("now") LocalDateTime now,
            @Param("cutoffTime") LocalDateTime cutoffTime);
    
    /** Find overdue reminders that should be marked as missed */
    @Query("SELECT r FROM MedicationReminder r WHERE r.status = 'PENDING' " +
           "AND r.scheduledTime < :cutoffTime")
    List<MedicationReminder> findOverdueReminders(@Param("cutoffTime") LocalDateTime cutoffTime);
    
    /** Find upcoming reminders for patient dashboard (next 24 hours) */
    @Query("SELECT r FROM MedicationReminder r WHERE r.patient.id = :patientId " +
           "AND r.scheduledTime BETWEEN :start AND :end " +
           "AND r.status IN ('PENDING', 'SNOOZED') " +
           "ORDER BY r.scheduledTime ASC")
    List<MedicationReminder> findUpcomingReminders(
            @Param("patientId") Long patientId,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    void deleteByMedicationId(Long medicationId);
    
    List<MedicationReminder> findByMedicationId(Long medicationId);
}
