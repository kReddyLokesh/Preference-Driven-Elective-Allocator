package com.eaoptimizer.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Entry point for the Cross-Department Elective & Seat Allocation Optimizer backend.
 *
 * EnableScheduling: powers the reallocation-offer-expiry sweep (FR-15) and the
 *   drop-window-close checks (FR-13), which run on fixed delays rather than
 *   being triggered by user requests.
 * EnableAsync: lets NotificationService fire emails without blocking the
 *   request thread that triggered them (e.g., finalizing an allocation run
 *   for thousands of students should not make the admin's HTTP request wait
 *   on an SMTP round trip per student).
 */
import org.springframework.context.annotation.Bean;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootApplication
@EnableScheduling
@EnableAsync
public class BackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(BackendApplication.class, args);
    }

    @Bean
    public CommandLineRunner databaseMigrationRunner(JdbcTemplate jdbcTemplate) {
        return args -> {
            try {
                jdbcTemplate.execute("ALTER TABLE preferences DROP INDEX uk_student_rank");
            } catch (Exception e) {
                // Ignore if index doesn't exist or is already dropped
            }
        };
    }
}
