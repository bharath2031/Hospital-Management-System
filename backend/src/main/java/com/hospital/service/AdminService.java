package com.hospital.service;

import com.hospital.dto.StaffDto;
import com.hospital.entity.Staff;
import com.hospital.entity.User;
import com.hospital.repository.StaffRepository;
import com.hospital.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final StaffRepository staffRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminService(UserRepository userRepository, StaffRepository staffRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.staffRepository = staffRepository;
        this.passwordEncoder = passwordEncoder;
    }

    private String generateSystemId(User.Role role, Long userId) {
        if (role == User.Role.DOCTOR) {
            return "DOC-" + userId;
        } else if (role == User.Role.NURSE) {
            return "NRS-" + userId;
        }
        return "STF-" + userId; // fallback
    }

    @Transactional
    public StaffDto.StaffResponse createStaff(StaffDto.CreateStaffRequest request) {
        User.Role role = User.Role.valueOf(request.getRole().toUpperCase());
        
        User user = User.builder()
                .systemId("TEMP")
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName())
                .phoneNumber(request.getPhoneNumber())
                .role(role)
                .isActive(true)
                .build();
        user = userRepository.save(user);

        String systemId = generateSystemId(role, user.getId());
        user.setSystemId(systemId);
        user = userRepository.save(user);

        Staff staff = Staff.builder()
                .user(user)
                .qualification(request.getQualification())
                .specialization(request.getSpecialization())
                .isAvailable(true)
                .build();
        staffRepository.save(staff);

        return StaffDto.StaffResponse.builder()
                .id(staff.getId())
                .systemId(user.getSystemId())
                .fullName(user.getFullName())
                .phoneNumber(user.getPhoneNumber())
                .qualification(staff.getQualification())
                .specialization(staff.getSpecialization())
                .role(user.getRole().name())
                .isAvailable(staff.getIsAvailable())
                .build();
    }

    public List<StaffDto.StaffResponse> getAllStaff() {
        return staffRepository.findAll().stream().map(staff -> StaffDto.StaffResponse.builder()
                .id(staff.getId())
                .systemId(staff.getUser().getSystemId())
                .fullName(staff.getUser().getFullName())
                .phoneNumber(staff.getUser().getPhoneNumber())
                .qualification(staff.getQualification())
                .specialization(staff.getSpecialization())
                .role(staff.getUser().getRole().name())
                .isAvailable(staff.getIsAvailable())
                .build()
        ).collect(Collectors.toList());
    }
}
