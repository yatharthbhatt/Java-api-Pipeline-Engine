package com.enterprise.pipeline.config;

import com.enterprise.pipeline.model.*;
import com.enterprise.pipeline.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Set;

/**
 * Seeds the database with initial data on application startup:
 * - Default admin user (admin / admin123)
 * - Default regular user (user / user123)
 * - Sample pipeline configurations
 * - Sample dynamic endpoint
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final PipelineConfigRepository pipelineConfigRepository;
    private final DynamicEndpointRepository endpointRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository,
                           PipelineConfigRepository pipelineConfigRepository,
                           DynamicEndpointRepository endpointRepository,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.pipelineConfigRepository = pipelineConfigRepository;
        this.endpointRepository = endpointRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        log.info("=== Initializing seed data ===");

        // Create admin user
        if (!userRepository.existsByUsername("admin")) {
            Set<Role> adminRoles = new HashSet<>();
            adminRoles.add(Role.ROLE_ADMIN);
            adminRoles.add(Role.ROLE_USER);
            User admin = new User("admin", passwordEncoder.encode("admin123"), "admin@enterprise.com", adminRoles);
            userRepository.save(admin);
            log.info("Created admin user: admin / admin123");
        }

        // Create regular user
        if (!userRepository.existsByUsername("user")) {
            Set<Role> userRoles = new HashSet<>();
            userRoles.add(Role.ROLE_USER);
            User user = new User("user", passwordEncoder.encode("user123"), "user@enterprise.com", userRoles);
            userRepository.save(user);
            log.info("Created regular user: user / user123");
        }

        // Create sample pipeline configs
        if (pipelineConfigRepository.count() == 0) {
            PipelineConfig csvPipeline = new PipelineConfig("Sales Data Pipeline", "Processes daily sales CSV reports", "CSV");
            pipelineConfigRepository.save(csvPipeline);

            PipelineConfig jsonPipeline = new PipelineConfig("User Analytics Pipeline", "Processes user behavior JSON data", "JSON");
            pipelineConfigRepository.save(jsonPipeline);

            PipelineConfig scheduledPipeline = new PipelineConfig("Daily Log Processor", "Processes daily server log files", "CSV");
            scheduledPipeline.setCronExpression("0 0 0 * * *"); // midnight UTC
            scheduledPipeline.setSchedulingEnabled(false); // disabled by default for demo
            pipelineConfigRepository.save(scheduledPipeline);

            log.info("Created 3 sample pipeline configurations");

            // Create sample dynamic endpoint
            DynamicEndpoint endpoint = new DynamicEndpoint(
                    "/api/v1/sales-data", "POST",
                    "Receives sales data and triggers the Sales Data Pipeline",
                    csvPipeline
            );
            endpointRepository.save(endpoint);
            log.info("Created sample dynamic endpoint: POST /api/v1/sales-data");
        }

        log.info("=== Seed data initialization complete ===");
    }
}
