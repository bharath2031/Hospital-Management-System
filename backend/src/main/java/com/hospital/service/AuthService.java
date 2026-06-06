package com.hospital.service;

import com.hospital.dto.AuthDto;
import com.hospital.entity.Patient;
import com.hospital.entity.ReminderPreference;
import com.hospital.entity.User;
import com.hospital.exception.BadRequestException;
import com.hospital.exception.DuplicateResourceException;
import com.hospital.exception.ResourceNotFoundException;
import com.hospital.repository.PatientRepository;
import com.hospital.repository.ReminderPreferenceRepository;
import com.hospital.repository.UserRepository;
import com.hospital.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Authentication service — handles registration, login, and token generation.
 * Creates patient records and default reminder preferences for PATIENT role users.
 * Uses system IDs (STF-X, PAT-X, ADM-X) instead of email for authentication.
 */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PatientRepository patientRepository;
    private final ReminderPreferenceRepository reminderPrefRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    public AuthService(UserRepository userRepository,
                       PatientRepository patientRepository,
                       ReminderPreferenceRepository reminderPrefRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       AuthenticationManager authenticationManager) {
        this.userRepository = userRepository;
        this.patientRepository = patientRepository;
        this.reminderPrefRepository = reminderPrefRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
    }

    private String generateSystemId(User.Role role, Long userId) {
        String prefix;
        switch (role) {
            case ADMIN: prefix = "ADM"; break;
            case DOCTOR: prefix = "DOC"; break;
            case NURSE: prefix = "NRS"; break;
            case PATIENT: prefix = "PAT"; break;
            default: prefix = "USR"; break;
        }
        return prefix + "-" + userId;
    }

    /** Register a new user (staff or patient) */
    @Transactional
    public AuthDto.AuthResponse register(AuthDto.RegisterRequest request) {
        User.Role role;
        try {
            role = User.Role.valueOf(request.getRole().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid role: " + request.getRole());
        }

        // First save user with a placeholder systemId to get the auto-generated ID
        User user = User.builder()
                .systemId("TEMP") // temporary placeholder
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName())
                .phoneNumber(request.getPhoneNumber())
                .role(role)
                .isActive(true)
                .build();
        user = userRepository.save(user);

        // Now generate the real system ID using the database-assigned ID
        String systemId = generateSystemId(role, user.getId());
        user.setSystemId(systemId);
        user = userRepository.save(user);

        Long patientId = null;

        // Auto-create patient record and reminder preferences for PATIENT role
        if (role == User.Role.PATIENT) {
            Patient.Gender genderEnum = null;
            if (request.getGender() != null && !request.getGender().isEmpty()) {
                try {
                    genderEnum = Patient.Gender.valueOf(request.getGender().toUpperCase());
                } catch (IllegalArgumentException e) {
                    // Ignore invalid gender or set to OTHER
                    genderEnum = Patient.Gender.OTHER;
                }
            }

            Patient patient = Patient.builder()
                    .user(user)
                    .dateOfBirth(request.getDateOfBirth())
                    .gender(genderEnum)
                    .bloodType(request.getBloodType())
                    .address(request.getAddress())
                    .emergencyContactName(request.getEmergencyContactName())
                    .emergencyContactPhone(request.getEmergencyContactPhone())
                    .medicalHistory(request.getMedicalHistory())
                    .allergies(request.getAllergies())
                    .build();
            patient = patientRepository.save(patient);
            patientId = patient.getId();

            ReminderPreference pref = ReminderPreference.builder()
                    .patient(patient)
                    .advanceNotificationMinutes(30)
                    .smsEnabled(true)
                    .inAppEnabled(true)
                    .build();
            reminderPrefRepository.save(pref);
        }

        String token = jwtService.generateToken(user.getId(), user.getSystemId(), user.getRole().name());

        return AuthDto.AuthResponse.builder()
                .token(token)
                .systemId(user.getSystemId())
                .fullName(user.getFullName())
                .role(user.getRole().name())
                .userId(user.getId())
                .patientId(patientId)
                .build();
    }

    /** Authenticate user and return JWT token */
    public AuthDto.AuthResponse login(AuthDto.LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getSystemId(), request.getPassword())
        );

        User user = userRepository.findBySystemId(request.getSystemId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Long patientId = null;
        if (user.getRole() == User.Role.PATIENT) {
            patientId = patientRepository.findByUserId(user.getId())
                    .map(Patient::getId)
                    .orElse(null);
        }

        String token = jwtService.generateToken(user.getId(), user.getSystemId(), user.getRole().name());

        return AuthDto.AuthResponse.builder()
                .token(token)
                .systemId(user.getSystemId())
                .fullName(user.getFullName())
                .role(user.getRole().name())
                .userId(user.getId())
                .patientId(patientId)
                .build();
    }

    /** Get current user profile from systemId */
    public AuthDto.UserProfile getProfile(String systemId) {
        User user = userRepository.findBySystemId(systemId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Long patientId = null;
        if (user.getRole() == User.Role.PATIENT) {
            patientId = patientRepository.findByUserId(user.getId())
                    .map(Patient::getId)
                    .orElse(null);
        }

        return AuthDto.UserProfile.builder()
                .id(user.getId())
                .systemId(user.getSystemId())
                .fullName(user.getFullName())
                .phoneNumber(user.getPhoneNumber())
                .role(user.getRole().name())
                .patientId(patientId)
                .build();
    }
}
