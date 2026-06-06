package com.hospital.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Map;

@Component
public class DatabaseFixer implements CommandLineRunner {

    private final JdbcTemplate jdbcTemplate;

    public DatabaseFixer(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(String... args) throws Exception {
        try {
            System.out.println("Running DatabaseFixer to repair roles and staff table...");

            // 1. Alter the role column to VARCHAR(50) to support seamless migrations
            try {
                jdbcTemplate.execute("ALTER TABLE users MODIFY COLUMN role VARCHAR(50) NOT NULL DEFAULT 'PATIENT'");
                System.out.println("Successfully altered users.role column to VARCHAR(50).");
            } catch (Exception ex) {
                System.out.println("Could not alter users.role column to VARCHAR (might already be updated): " + ex.getMessage());
            }

            // 2. Update legacy STAFF roles to DOCTOR and system_id to DOC-X
            int updatedRows = jdbcTemplate.update("UPDATE users SET role = 'DOCTOR', system_id = REPLACE(system_id, 'STF', 'DOC') WHERE role = 'STAFF' OR system_id LIKE 'STF-%'");
            System.out.println("Updated " + updatedRows + " legacy staff users to DOCTOR.");

            // 3. For any user with role DOCTOR or NURSE, ensure they have a corresponding record in the staffs table
            List<Map<String, Object>> staffUsers = jdbcTemplate.queryForList("SELECT id, role FROM users WHERE role IN ('DOCTOR', 'NURSE')");
            for (Map<String, Object> u : staffUsers) {
                Long userId = ((Number) u.get("id")).longValue();
                String role = (String) u.get("role");
                
                // Check if a staff record exists for this user
                List<Map<String, Object>> existingStaff = jdbcTemplate.queryForList("SELECT id FROM staffs WHERE user_id = ?", userId);
                if (existingStaff.isEmpty()) {
                    jdbcTemplate.update("INSERT INTO staffs (user_id, qualification, specialization, is_available) VALUES (?, ?, ?, TRUE)", 
                        userId, 
                        role + " Qualification", 
                        "General " + role
                    );
                    System.out.println("Created missing staff record for user ID: " + userId + " (" + role + ")");
                }
            }

            System.out.println("DatabaseFixer execution completed successfully.");
        } catch (Exception e) {
            System.err.println("Error repairing database: " + e.getMessage());
            e.printStackTrace();
        }
    }
}

