package com.company.enrollment.service;

import com.company.enrollment.dto.StudentRequest;
import com.company.enrollment.model.Student;
import com.company.enrollment.repository.CourseEnrollmentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
public class StudentServiceImpl implements StudentService {

    private static final Logger log = LoggerFactory.getLogger(StudentServiceImpl.class);

    private final CourseEnrollmentRepository repository;

    public StudentServiceImpl(CourseEnrollmentRepository repository) {
        this.repository = repository;
    }

    @Override
    public void registerOrUpdateStudent(String studentId, StudentRequest request) {
        Objects.requireNonNull(request, "Student request must not be null");
        Student student = new Student(
                studentId,
                request.name(),
                request.completedPrerequisites()
        );
        registerStudent(student);
    }

    @Override
    public void registerStudent(Student student) {
        Objects.requireNonNull(student, "Student must not be null");
        repository.executeWrite(() -> {
            repository.registerStudent(student);
            log.info("Registered/updated student {} with prerequisites {}",
                    student.id(), student.completedPrerequisites());
        });
    }
}
