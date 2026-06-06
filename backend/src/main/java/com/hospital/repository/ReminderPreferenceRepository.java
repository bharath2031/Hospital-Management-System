package com.hospital.repository;

import com.hospital.entity.ReminderPreference;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface ReminderPreferenceRepository extends JpaRepository<ReminderPreference, Long> {
    Optional<ReminderPreference> findByPatientId(Long patientId);
}
