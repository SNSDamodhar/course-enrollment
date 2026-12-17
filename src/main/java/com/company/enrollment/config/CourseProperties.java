package com.company.enrollment.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "app.course")
@Validated
public record CourseProperties(
        @NotBlank(message = "Course ID must not be blank")
        String id,
        @NotBlank(message = "Course name must not be blank")
        String name,
        @Positive(message = "Course capacity must be greater than zero")
        int capacity,
        @NotBlank(message = "Required prerequisite must not be blank")
        String requiredPrerequisite
) {
}
