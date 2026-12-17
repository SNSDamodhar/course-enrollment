package com.company.enrollment.dto;

import com.company.enrollment.model.EnrollmentStatus;

import java.util.List;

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
