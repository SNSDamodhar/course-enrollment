package com.company.enrollment.config;

import com.company.enrollment.model.Student;
import com.company.enrollment.service.StudentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.util.Set;

@Configuration
@Profile("!test")
@ConditionalOnProperty(name = "app.seed-data.enabled", havingValue = "true", matchIfMissing = true)
public class DataInitializer {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    @Bean
    ApplicationRunner initializeStudents(StudentService studentService) {
        return args -> {
            studentService.registerStudent(
                    new Student("STU001", "Alice", Set.of("CORE_JAVA"))
            );
            studentService.registerStudent(
                    new Student("STU002", "Bob", Set.of("CORE_JAVA"))
            );
            studentService.registerStudent(
                    new Student("STU003", "Charlie", Set.of("CORE_JAVA"))
            );
            studentService.registerStudent(
                    new Student("STU004", "David", Set.of("CORE_JAVA"))
            );
            studentService.registerStudent(
                    new Student("STU005", "Emma", Set.of())
            );
            log.info("Initialized seed student records");
        };
    }
}
