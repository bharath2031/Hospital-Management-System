package com.hospital;

import io.github.cdimascio.dotenv.Dotenv;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Hospital Management System — Main Application Entry Point
 * 
 * Features:
 * - Staff & Patient portals with JWT authentication
 * - Medication reminder system with SMS (Twilio)
 * - AI chatbot powered by Groq API
 * - Immutable audit logging for compliance
 */
@SpringBootApplication
@EnableScheduling
public class HospitalApplication {

    public static void main(String[] args) {
        // Load .env file and set values as system properties
        // so Spring Boot's ${...} placeholders in application.yml resolve correctly
        Dotenv dotenv = Dotenv.configure()
                .ignoreIfMissing()
                .load();

        dotenv.entries().forEach(entry ->
            System.setProperty(entry.getKey(), entry.getValue())
        );

        SpringApplication.run(HospitalApplication.class, args);
    }
}
