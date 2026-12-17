package com.company.enrollment.service;

import com.company.enrollment.dto.CourseResponse;
import com.company.enrollment.dto.EnrollmentResponse;
import com.company.enrollment.dto.WaitlistResponse;
import com.company.enrollment.exception.BusinessException;
import com.company.enrollment.exception.ResourceNotFoundException;
import com.company.enrollment.model.CourseOffering;
import com.company.enrollment.model.Enrollment;
import com.company.enrollment.model.EnrollmentStatus;
import com.company.enrollment.model.Student;
import com.company.enrollment.repository.CourseEnrollmentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class EnrollmentServiceImpl implements EnrollmentService {

    private static final Logger log = LoggerFactory.getLogger(EnrollmentServiceImpl.class);

    private final CourseEnrollmentRepository repository;

    public EnrollmentServiceImpl(CourseEnrollmentRepository repository) {
        this.repository = repository;
    }

    @Override
    public EnrollmentResponse enrollStudent(String courseId, String studentId) {
        String normalizedCourseId = normalizeId(courseId, "Course ID");
        String normalizedStudentId = normalizeId(studentId, "Student ID");

        return repository.executeWrite(() -> {
            CourseOffering course = validateCourse(normalizedCourseId);
            Student student = validateStudent(normalizedStudentId);

            Enrollment existing = repository.getEnrollment(normalizedCourseId, normalizedStudentId);
            if (existing != null && existing.status() != EnrollmentStatus.DROPPED) {
                if (existing.status() == EnrollmentStatus.ENROLLED) {
                    throw new BusinessException(
                            HttpStatus.CONFLICT,
                            "ALREADY_ENROLLED",
                            "Student is already enrolled in this course"
                    );
                }
                int position = repository.getWaitlistPosition(normalizedStudentId);
                throw new BusinessException(
                        HttpStatus.CONFLICT,
                        "ALREADY_WAITLISTED",
                        "Student is already on the waitlist at position " + position
                );
            }

            validatePrerequisite(course, student);

            EnrollmentStatus status;
            Integer waitlistPosition = null;
            String message;

            if (repository.getEnrolledCount() < course.capacity()) {
                if (!repository.isWaitlistEmpty()) {
                    log.error("Invariant violation: course {} has available seats ({}/{}) while waitlist is non-empty",
                            course.id(), repository.getEnrolledCount(), course.capacity());
                    throw new IllegalStateException("Course capacity and waitlist state are inconsistent");
                }
                status = EnrollmentStatus.ENROLLED;
                repository.addEnrolledStudent(normalizedStudentId);
                message = "Enrollment successful";
                log.info("Enrolled student {} in course {} ({}/{})",
                        normalizedStudentId, course.id(), repository.getEnrolledCount(), course.capacity());
            } else {
                status = EnrollmentStatus.WAITLISTED;
                repository.addWaitlistedStudent(normalizedStudentId);
                waitlistPosition = repository.getWaitlistCount();
                message = "Course is full. Student added to waitlist";
                log.info("Waitlisted student {} in course {} at position {}",
                        normalizedStudentId, course.id(), waitlistPosition);
            }

            repository.saveEnrollment(new Enrollment(
                    normalizedStudentId, normalizedCourseId, status, Instant.now()
            ));

            return createResponse(
                    course, normalizedStudentId, status, message, waitlistPosition, List.of()
            );
        });
    }

    @Override
    public EnrollmentResponse dropStudent(String courseId, String studentId) {
        String normalizedCourseId = normalizeId(courseId, "Course ID");
        String normalizedStudentId = normalizeId(studentId, "Student ID");

        return repository.executeWrite(() -> {
            CourseOffering course = validateCourse(normalizedCourseId);
            validateStudent(normalizedStudentId);

            Enrollment enrollment = repository.getEnrollment(normalizedCourseId, normalizedStudentId);
            if (enrollment == null) {
                throw new BusinessException(
                        HttpStatus.CONFLICT,
                        "ENROLLMENT_NOT_FOUND",
                        "Student has no enrollment record for this course"
                );
            }

            if (enrollment.status() == EnrollmentStatus.DROPPED) {
                throw new BusinessException(
                        HttpStatus.CONFLICT,
                        "ALREADY_DROPPED",
                        "Student has already dropped this course"
                );
            }

            if (enrollment.status() != EnrollmentStatus.ENROLLED) {
                throw new BusinessException(
                        HttpStatus.CONFLICT,
                        "NOT_ENROLLED",
                        "Only enrolled students can drop this course"
                );
            }

            repository.removeEnrolledStudent(normalizedStudentId);
            repository.saveEnrollment(enrollment.withStatus(EnrollmentStatus.DROPPED));
            log.info("Dropped student {} from course {}", normalizedStudentId, course.id());

            List<String> promotedStudents = promoteWaitlistedStudents(course);

            return createResponse(
                    course,
                    normalizedStudentId,
                    EnrollmentStatus.DROPPED,
                    "Student dropped successfully",
                    null,
                    promotedStudents
            );
        });
    }

    private List<String> promoteWaitlistedStudents(CourseOffering course) {
        List<String> promotedStudents = new ArrayList<>();

        while (repository.getEnrolledCount() < course.capacity()) {
            Optional<String> nextCandidate = repository.pollFirstWaitlistedStudent();
            if (nextCandidate.isEmpty()) {
                break;
            }

            String nextStudentId = nextCandidate.get();
            Enrollment existing = repository.getEnrollment(course.id(), nextStudentId);
            if (existing == null) {
                log.error("Waitlisted student {} missing enrollment record for course {}; skipping",
                        nextStudentId, course.id());
                continue;
            }

            Student student = repository.getStudent(nextStudentId);
            if (student == null || !isEligible(course, student)) {
                repository.saveEnrollment(existing.withStatus(EnrollmentStatus.DROPPED));
                log.info("Skipped ineligible waitlisted student {} for course {}; marked DROPPED",
                        nextStudentId, course.id());
                continue;
            }

            repository.saveEnrollment(existing.withStatus(EnrollmentStatus.ENROLLED));
            repository.addEnrolledStudent(nextStudentId);
            promotedStudents.add(nextStudentId);
            log.info("Promoted waitlisted student {} to ENROLLED in course {}", nextStudentId, course.id());
        }

        return List.copyOf(promotedStudents);
    }

    @Override
    public CourseResponse getCourseDetails(String courseId) {
        String normalizedCourseId = normalizeId(courseId, "Course ID");
        return repository.executeRead(() -> {
            CourseOffering course = validateCourse(normalizedCourseId);
            int enrolledCount = repository.getEnrolledCount();

            return new CourseResponse(
                    course.id(),
                    course.name(),
                    course.capacity(),
                    enrolledCount,
                    course.capacity() - enrolledCount,
                    repository.getEnrolledStudentIds(),
                    repository.getWaitlistedStudentIds()
            );
        });
    }

    @Override
    public WaitlistResponse getWaitlist(String courseId) {
        String normalizedCourseId = normalizeId(courseId, "Course ID");
        return repository.executeRead(() -> {
            CourseOffering course = validateCourse(normalizedCourseId);
            List<String> waitlistedStudents = repository.getWaitlistedStudentIds();
            return new WaitlistResponse(
                    course.id(),
                    waitlistedStudents.size(),
                    waitlistedStudents
            );
        });
    }

    private String normalizeId(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " is required");
        }
        return value.trim();
    }

    private CourseOffering validateCourse(String courseId) {
        CourseOffering course = repository.getCourse();
        if (!course.id().equals(courseId)) {
            throw new ResourceNotFoundException("Course not found: " + courseId);
        }
        return course;
    }

    private Student validateStudent(String studentId) {
        Student student = repository.getStudent(studentId);
        if (student == null) {
            throw new ResourceNotFoundException("Student not found: " + studentId);
        }
        return student;
    }

    private void validatePrerequisite(CourseOffering course, Student student) {
        if (!isEligible(course, student)) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "PREREQUISITE_NOT_MET",
                    "Student does not satisfy the required prerequisite: "
                            + course.requiredPrerequisite()
            );
        }
    }

    private boolean isEligible(CourseOffering course, Student student) {
        return student.completedPrerequisites()
                .contains(course.requiredPrerequisite());
    }

    private EnrollmentResponse createResponse(
            CourseOffering course,
            String studentId,
            EnrollmentStatus status,
            String message,
            Integer waitlistPosition,
            List<String> promotedStudents) {

        return new EnrollmentResponse(
                course.id(),
                studentId,
                status,
                message,
                repository.getEnrolledCount(),
                course.capacity(),
                waitlistPosition,
                promotedStudents
        );
    }
}
