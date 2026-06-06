package com.hospital.service;

import com.hospital.entity.Staff;
import com.hospital.exception.ResourceNotFoundException;
import com.hospital.repository.StaffRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StaffService {

    private final StaffRepository staffRepository;

    public StaffService(StaffRepository staffRepository) {
        this.staffRepository = staffRepository;
    }

    @Transactional
    public void updateAvailability(String systemId, boolean isAvailable) {
        Staff staff = staffRepository.findAll().stream()
                .filter(s -> s.getUser().getSystemId().equals(systemId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Staff member not found with system ID: " + systemId));
        
        staff.setIsAvailable(isAvailable);
        staffRepository.save(staff);
    }
}
