package com.hospital.repository;

import com.hospital.entity.Medication;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface MedicationRepository extends JpaRepository<Medication, Long> {
    List<Medication> findByPatientIdOrderByCreatedAtDesc(Long patientId);
    List<Medication> findByPatientIdAndStatus(Long patientId, Medication.MedicationStatus status);
}
