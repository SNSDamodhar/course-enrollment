package com.company.enrollment.controller;

import com.company.enrollment.dto.StudentRequest;
import com.company.enrollment.service.StudentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/students")
@Validated
public class StudentController {

    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    @PutMapping("/{studentId}")
    public ResponseEntity<Void> registerOrUpdateStudent(
            @PathVariable @NotBlank(message = "Student ID is required")
            @Size(max = 64, message = "Student ID must not exceed 64 characters") String studentId,
            @Valid @RequestBody StudentRequest request) {

        studentService.registerOrUpdateStudent(studentId, request);
        return ResponseEntity.noContent().build();
    }
}
