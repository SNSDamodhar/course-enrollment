package com.company.enrollment.config;

import com.company.enrollment.model.Student;
import com.company.enrollment.service.EnrollmentService;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Set;

@Configuration
public class DataInitializer {

    @Bean
    ApplicationRunner initializeStudents(EnrollmentService enrollmentService) {
        return args -> {
            enrollmentService.registerStudent(
                    new Student("STU001", "Alice", Set.of("CORE_JAVA"))
            );
            enrollmentService.registerStudent(
                    new Student("STU002", "Bob", Set.of("CORE_JAVA"))
            );
            enrollmentService.registerStudent(
                    new Student("STU003", "Charlie", Set.of("CORE_JAVA"))
            );
            enrollmentService.registerStudent(
                    new Student("STU004", "David", Set.of("CORE_JAVA"))
            );
            enrollmentService.registerStudent(
                    new Student("STU005", "Emma", Set.of())
            );
        };
    }
}
