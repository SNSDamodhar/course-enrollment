package com.company.enrollment.controller;

import com.company.enrollment.dto.EnrollmentRequest;
import com.company.enrollment.dto.EnrollmentResponse;
import com.company.enrollment.service.EnrollmentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/courses/{courseId}/enrollments")
@Validated
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    public EnrollmentController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @PostMapping
    public ResponseEntity<EnrollmentResponse> enrollStudent(
            @PathVariable @NotBlank(message = "Course ID is required")
            @Size(max = 64, message = "Course ID must not exceed 64 characters") String courseId,
            @Valid @RequestBody EnrollmentRequest request) {

        EnrollmentResponse response = enrollmentService.enrollStudent(
                courseId, request.studentId()
        );
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{studentId}")
                .buildAndExpand(response.studentId())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    @DeleteMapping("/{studentId}")
    public ResponseEntity<EnrollmentResponse> dropStudent(
            @PathVariable @NotBlank(message = "Course ID is required")
            @Size(max = 64, message = "Course ID must not exceed 64 characters") String courseId,
            @PathVariable @NotBlank(message = "Student ID is required")
            @Size(max = 64, message = "Student ID must not exceed 64 characters") String studentId) {

        return ResponseEntity.ok(
                enrollmentService.dropStudent(courseId, studentId)
        );
    }
}
