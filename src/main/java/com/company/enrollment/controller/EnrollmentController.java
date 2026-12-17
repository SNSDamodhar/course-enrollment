package com.company.enrollment.controller;

import com.company.enrollment.dto.EnrollmentRequest;
import com.company.enrollment.dto.EnrollmentResponse;
import com.company.enrollment.service.EnrollmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/courses/{courseId}/enrollments")
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    public EnrollmentController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @PostMapping
    public ResponseEntity<EnrollmentResponse> enrollStudent(
            @PathVariable String courseId,
            @Valid @RequestBody EnrollmentRequest request) {

        EnrollmentResponse response = enrollmentService.enrollStudent(
                courseId, request.studentId()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @DeleteMapping("/{studentId}")
    public ResponseEntity<EnrollmentResponse> dropStudent(
            @PathVariable String courseId,
            @PathVariable String studentId) {

        return ResponseEntity.ok(
                enrollmentService.dropStudent(courseId, studentId)
        );
    }
}
