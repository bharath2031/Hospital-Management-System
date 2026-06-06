package com.hospital.repository;

import com.hospital.entity.Treatment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface TreatmentRepository extends JpaRepository<Treatment, Long> {
    List<Treatment> findByPatientIdOrderByCreatedAtDesc(Long patientId);
    List<Treatment> findByPatientIdAndStatus(Long patientId, Treatment.TreatmentStatus status);
}
