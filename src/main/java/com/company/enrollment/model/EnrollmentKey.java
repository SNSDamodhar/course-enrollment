package com.company.enrollment.model;

public record EnrollmentKey(String courseId, String studentId) {
    public EnrollmentKey {
        if (courseId == null || courseId.isBlank()) {
            throw new IllegalArgumentException("Course ID is required");
        }
        if (studentId == null || studentId.isBlank()) {
            throw new IllegalArgumentException("Student ID is required");
        }
        courseId = courseId.trim();
        studentId = studentId.trim();
    }
}
