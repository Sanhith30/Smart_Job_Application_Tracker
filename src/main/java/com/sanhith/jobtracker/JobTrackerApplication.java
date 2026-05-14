package com.sanhith.jobtracker;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Environment;

/**
 * JobTrackerApplication — Spring Boot Entry Point
 *
 * <p>The {@code @SpringBootApplication} annotation is a convenience
 * meta-annotation that combines three annotations:
 * <ul>
 *   <li>{@code @Configuration}    — marks this as a source of Spring bean definitions</li>
 *   <li>{@code @EnableAutoConfiguration} — tells Spring Boot to auto-configure beans
 *       based on classpath dependencies (e.g., sees MySQL driver → auto-configures DataSource)</li>
 *   <li>{@code @ComponentScan}    — scans all classes in com.sanhith.jobtracker.*
 *       for @Component, @Service, @Repository, @Controller, etc.</li>
 * </ul>
 *
 * <p>OOP Principle Applied: <strong>Single Responsibility</strong> — this class
 * has exactly one job: bootstrap the Spring application context.
 * All business logic lives in Service layer classes.
 *
 * @author Sanhith
 * @version 1.0.0
 */
@SpringBootApplication
public class JobTrackerApplication {

    // SLF4J logger — backed by Logback (Spring Boot default)
    // Logger is static + final: one instance per class, never changes
    private static final Logger log = LoggerFactory.getLogger(JobTrackerApplication.class);

    /**
     * Application entry point.
     *
     * @param args command-line arguments (passed through to Spring)
     */
    public static void main(String[] args) {

        log.info("==========================================================");
        log.info("  Starting Smart Job Application Tracker...");
        log.info("==========================================================");

        // SpringApplication.run() bootstraps the entire Spring context:
        // 1. Loads application.properties
        // 2. Creates the embedded Tomcat server
        // 3. Registers all @Beans, @Services, @Repositories, @Controllers
        // 4. Sets up Spring Security filter chain
        // 5. Opens the HTTP port (default: 8080)
        ConfigurableApplicationContext context = SpringApplication.run(JobTrackerApplication.class, args);

        // Log startup info (useful for debugging / AWS EC2 deployment)
        Environment env = context.getEnvironment();
        String port       = env.getProperty("server.port", "8080");
        String appName    = env.getProperty("spring.application.name", "Job Tracker");
        String dbUrl      = env.getProperty("spring.datasource.url", "N/A");

        log.info("==========================================================");
        log.info("  Application '{}' started successfully!", appName);
        log.info("  Local URL     : http://localhost:{}", port);
        log.info("  API Base URL  : http://localhost:{}/api", port);
        log.info("  Database URL  : {}", dbUrl);
        log.info("  Swagger UI    : http://localhost:{}/swagger-ui.html", port);
        log.info("==========================================================");
    }
}
