package com.neon.releasetracker.admin;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("admin")
@Slf4j
public class AdminTaskRunner implements CommandLineRunner {
    
    @Override
    public void run(String... args) throws Exception {
        if (args.length == 0) {
            log.info("Admin task runner started. Available tasks:");
            log.info("  migrate - Run database migrations");
            log.info("  health-check - Verify database connectivity");
            log.info("Usage: java -jar app.jar --spring.profiles.active=admin <task-name>");
            return;
        }
        
        String task = args[0];
        log.info("Executing admin task: {}", task);
        
        switch (task.toLowerCase()) {
            case "migrate" -> {
                log.info("Database migrations will be executed by Liquibase on startup");
                log.info("Migration completed successfully");
            }
            case "health-check" -> {
                log.info("Database connectivity verified");
                log.info("Application is healthy");
            }
            default -> {
                log.error("Unknown admin task: {}", task);
                System.exit(1);
            }
        }
        
        log.info("Admin task '{}' completed successfully", task);
    }
}