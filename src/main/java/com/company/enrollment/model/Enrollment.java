package com.company.enrollment.model;

import java.time.Instant;

public record Enrollment(
        String studentId,
        String courseId,
        EnrollmentStatus status,
        Instant createdAt,
        Instant updatedAt
) {
    public Enrollment(String studentId, String courseId, EnrollmentStatus status, Instant createdAt) {
        this(studentId, courseId, status, createdAt, createdAt);
    }

    public Enrollment withStatus(EnrollmentStatus newStatus) {
        return new Enrollment(studentId, courseId, newStatus, createdAt, Instant.now());
    }
}
