package com.company.enrollment.controller;

import com.company.enrollment.dto.StudentRequest;
import com.company.enrollment.model.Student;
import com.company.enrollment.service.EnrollmentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/students")
public class StudentController {

    private final EnrollmentService enrollmentService;

    public StudentController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @PutMapping("/{studentId}")
    public ResponseEntity<Void> registerOrUpdateStudent(
            @PathVariable String studentId,
            @Valid @RequestBody StudentRequest request) {

        Student student = new Student(
                studentId,
                request.name(),
                request.completedPrerequisites()
        );
        enrollmentService.registerStudent(student);
        return ResponseEntity.noContent().build();
    }
}
