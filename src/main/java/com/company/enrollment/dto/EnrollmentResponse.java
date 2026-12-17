package com.company.enrollment.dto;

import com.company.enrollment.model.EnrollmentStatus;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record EnrollmentResponse(
        String courseId,
        String studentId,
        EnrollmentStatus status,
        String message,
        int enrolledCount,
        int capacity,
        Integer waitlistPosition,
        List<String> promotedStudentIds
) {
}
