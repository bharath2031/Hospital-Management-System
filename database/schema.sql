-- ============================================================================
-- Hospital Management System — Database Schema
-- MySQL 8.0+
-- ============================================================================

CREATE DATABASE IF NOT EXISTS hospital_management;
USE hospital_management;

-- ============================================================================
-- 1. USERS TABLE — Staff, Patients, and Admins
-- ============================================================================
CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    system_id VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(255) NOT NULL,
    phone_number VARCHAR(20),
    role ENUM('ADMIN', 'DOCTOR', 'NURSE', 'PATIENT') NOT NULL DEFAULT 'PATIENT',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_users_system_id (system_id),
    INDEX idx_users_role (role)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 2. PATIENTS TABLE — Patient Demographics
-- ============================================================================
CREATE TABLE patients (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    date_of_birth DATE,
    gender ENUM('MALE', 'FEMALE', 'OTHER') DEFAULT 'OTHER',
    blood_type VARCHAR(5),
    address TEXT,
    emergency_contact_name VARCHAR(255),
    emergency_contact_phone VARCHAR(20),
    medical_history TEXT,
    allergies TEXT,
    insurance_number VARCHAR(100),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_patients_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 2b. STAFFS TABLE — Staff Qualifications and Details
-- ============================================================================
CREATE TABLE staffs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    qualification VARCHAR(255),
    specialization VARCHAR(255),
    is_available BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_staffs_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 3. MEDICATIONS TABLE — Prescriptions with frequency for reminders
-- ============================================================================
CREATE TABLE medications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    name VARCHAR(255) NOT NULL,
    dosage VARCHAR(100) NOT NULL,
    frequency VARCHAR(100) NOT NULL,
    frequency_hours INT NOT NULL DEFAULT 24,
    duration_days INT,
    start_date DATE NOT NULL,
    end_date DATE,
    prescribed_by BIGINT,
    status ENUM('ACTIVE', 'COMPLETED', 'DISCONTINUED', 'PAUSED') NOT NULL DEFAULT 'ACTIVE',
    notes TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE,
    FOREIGN KEY (prescribed_by) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_medications_patient (patient_id),
    INDEX idx_medications_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 4. TREATMENTS TABLE — Diagnoses and Treatment Plans
-- ============================================================================
CREATE TABLE treatments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    diagnosis VARCHAR(500) NOT NULL,
    treatment_plan TEXT,
    doctor_notes TEXT,
    prescribed_by BIGINT,
    status ENUM('ACTIVE', 'COMPLETED', 'ON_HOLD') NOT NULL DEFAULT 'ACTIVE',
    start_date DATE NOT NULL,
    end_date DATE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE,
    FOREIGN KEY (prescribed_by) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_treatments_patient (patient_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 5. APPOINTMENTS TABLE
-- ============================================================================
CREATE TABLE appointments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    doctor_id BIGINT,
    appointment_date DATETIME NOT NULL,
    type VARCHAR(100) NOT NULL DEFAULT 'GENERAL',
    status ENUM('SCHEDULED', 'CONFIRMED', 'COMPLETED', 'CANCELLED', 'REQUESTED') NOT NULL DEFAULT 'SCHEDULED',
    notes TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE,
    FOREIGN KEY (doctor_id) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_appointments_patient (patient_id),
    INDEX idx_appointments_date (appointment_date),
    INDEX idx_appointments_doctor (doctor_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 6. LAB RESULTS TABLE
-- ============================================================================
CREATE TABLE lab_results (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    test_name VARCHAR(255) NOT NULL,
    result VARCHAR(255),
    unit VARCHAR(50),
    reference_range VARCHAR(100),
    test_date DATE NOT NULL,
    ordered_by BIGINT,
    status ENUM('PENDING', 'COMPLETED', 'REVIEWED') NOT NULL DEFAULT 'PENDING',
    notes TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE,
    FOREIGN KEY (ordered_by) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_lab_results_patient (patient_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 7. MEDICATION REMINDERS TABLE — Individual reminder instances
-- ============================================================================
CREATE TABLE medication_reminders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    medication_id BIGINT NOT NULL,
    patient_id BIGINT NOT NULL,
    scheduled_time DATETIME NOT NULL,
    advance_minutes INT NOT NULL DEFAULT 30,
    status ENUM('PENDING', 'TAKEN', 'MISSED', 'SNOOZED') NOT NULL DEFAULT 'PENDING',
    taken_at TIMESTAMP NULL,
    phone_number VARCHAR(20),
    sms_sent BOOLEAN NOT NULL DEFAULT FALSE,
    sms_sent_at TIMESTAMP NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (medication_id) REFERENCES medications(id) ON DELETE CASCADE,
    FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE,
    INDEX idx_reminders_patient (patient_id),
    INDEX idx_reminders_scheduled (scheduled_time),
    INDEX idx_reminders_status (status),
    INDEX idx_reminders_medication (medication_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 8. REMINDER PREFERENCES TABLE — Patient customization
-- ============================================================================
CREATE TABLE reminder_preferences (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    patient_id BIGINT NOT NULL UNIQUE,
    advance_notification_minutes INT NOT NULL DEFAULT 30,
    sms_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    in_app_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    quiet_hours_start TIME DEFAULT '22:00:00',
    quiet_hours_end TIME DEFAULT '07:00:00',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE,
    INDEX idx_reminder_prefs_patient (patient_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 9. CHAT HISTORY TABLE — AI Chatbot conversations
-- ============================================================================
CREATE TABLE chat_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    role ENUM('USER', 'ASSISTANT') NOT NULL,
    message TEXT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE,
    INDEX idx_chat_patient (patient_id),
    INDEX idx_chat_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 10. AUDIT LOGS TABLE — Immutable audit trail
-- This table intentionally has NO UPDATE or DELETE operations in the application.
-- ============================================================================
CREATE TABLE audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    staff_id BIGINT,
    staff_name VARCHAR(255),
    action_type ENUM('CREATE', 'UPDATE', 'DELETE') NOT NULL,
    entity_type VARCHAR(100) NOT NULL,
    entity_id BIGINT,
    patient_id BIGINT,
    description TEXT NOT NULL,
    old_value JSON,
    new_value JSON,
    ip_address VARCHAR(45),
    is_immutable BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (staff_id) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_audit_staff (staff_id),
    INDEX idx_audit_patient (patient_id),
    INDEX idx_audit_entity (entity_type, entity_id),
    INDEX idx_audit_created (created_at),
    INDEX idx_audit_action (action_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- SEED DATA — Default admin account
-- Password: admin123 (BCrypt hashed)
-- ============================================================================
INSERT INTO users (system_id, password_hash, full_name, phone_number, role) VALUES
('ADM-1', '$2a$10$Sp63OGPnp53Qlg5gXO7dt.e55z9vNn9SYd1HIq9TdtsGBqQqCdW0m', 'System Administrator', '+1234567890', 'ADMIN');

-- Sample doctor member
INSERT INTO users (system_id, password_hash, full_name, phone_number, role) VALUES
('DOC-2', '$2a$10$Sp63OGPnp53Qlg5gXO7dt.e55z9vNn9SYd1HIq9TdtsGBqQqCdW0m', 'Dr. Sarah Smith', '+1234567891', 'DOCTOR');

-- Sample patient user
INSERT INTO users (system_id, password_hash, full_name, phone_number, role) VALUES
('PAT-3', '$2a$10$Sp63OGPnp53Qlg5gXO7dt.e55z9vNn9SYd1HIq9TdtsGBqQqCdW0m', 'John Doe', '+1234567892', 'PATIENT');

-- Sample patient record
INSERT INTO patients (user_id, date_of_birth, gender, blood_type, address, emergency_contact_name, emergency_contact_phone, medical_history, allergies)
VALUES (3, '1985-03-15', 'MALE', 'O+', '123 Main Street, Springfield', 'Jane Doe', '+1234567893', 'No significant history', 'Penicillin');

-- Default reminder preferences for sample patient
INSERT INTO reminder_preferences (patient_id, advance_notification_minutes, sms_enabled, in_app_enabled)
VALUES (1, 30, TRUE, TRUE);
