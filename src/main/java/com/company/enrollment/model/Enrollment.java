package com.company.enrollment.model;

import java.time.Instant;

public record Enrollment(
        String studentId,
        String courseId,
        EnrollmentStatus status,
        Instant createdAt
) {
    public Enrollment withStatus(EnrollmentStatus newStatus) {
        return new Enrollment(studentId, courseId, newStatus, createdAt);
    }
}
