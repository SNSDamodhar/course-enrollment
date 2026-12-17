package com.company.enrollment.service;

import com.company.enrollment.dto.CourseResponse;
import com.company.enrollment.dto.EnrollmentResponse;
import com.company.enrollment.exception.BusinessException;
import com.company.enrollment.exception.ResourceNotFoundException;
import com.company.enrollment.model.CourseOffering;
import com.company.enrollment.model.Enrollment;
import com.company.enrollment.model.EnrollmentStatus;
import com.company.enrollment.model.Student;
import com.company.enrollment.repository.InMemoryCourseStore;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;

@Service
public class EnrollmentServiceImpl implements EnrollmentService {

    private final InMemoryCourseStore store;
    private final ReentrantLock lock = new ReentrantLock();

    public EnrollmentServiceImpl(InMemoryCourseStore store) {
        this.store = store;
    }

    @Override
    public EnrollmentResponse enrollStudent(String courseId, String studentId) {
        lock.lock();
        try {
            CourseOffering course = validateCourse(courseId);
            Student student = validateStudent(studentId);

            Enrollment existing = store.getEnrollment(studentId);
            if (existing != null && existing.status() != EnrollmentStatus.DROPPED) {
                throw new BusinessException(
                        "Student already has an active enrollment request"
                );
            }

            validatePrerequisite(course, student);

            EnrollmentStatus status;
            Integer waitlistPosition = null;
            String message;

            if (store.getEnrolledCount() < course.capacity()) {
                status = EnrollmentStatus.ENROLLED;
                store.addEnrolledStudent(studentId);
                message = "Enrollment successful";
            } else {
                status = EnrollmentStatus.WAITLISTED;
                store.addWaitlistedStudent(studentId);
                waitlistPosition = store.getWaitlistedStudentIds().size();
                message = "Course is full. Student added to waitlist";
            }

            store.saveEnrollment(new Enrollment(
                    studentId, courseId, status, Instant.now()
            ));

            return createResponse(
                    course, studentId, status, message, waitlistPosition, List.of()
            );
        } finally {
            lock.unlock();
        }
    }

    @Override
    public EnrollmentResponse dropStudent(String courseId, String studentId) {
        lock.lock();
        try {
            CourseOffering course = validateCourse(courseId);
            Enrollment enrollment = store.getEnrollment(studentId);

            if (enrollment == null || !enrollment.courseId().equals(courseId)) {
                throw new BusinessException(
                        "Student has no enrollment record for this course"
                );
            }

            if (enrollment.status() != EnrollmentStatus.ENROLLED) {
                throw new BusinessException(
                        "Only enrolled students can drop this course"
                );
            }

            store.removeEnrolledStudent(studentId);
            store.saveEnrollment(enrollment.withStatus(EnrollmentStatus.DROPPED));

            List<String> promotedStudents = promoteWaitlistedStudents(course);

            return createResponse(
                    course,
                    studentId,
                    EnrollmentStatus.DROPPED,
                    "Student dropped successfully",
                    null,
                    promotedStudents
            );
        } finally {
            lock.unlock();
        }
    }

    private List<String> promoteWaitlistedStudents(CourseOffering course) {
        List<String> promotedStudents = new ArrayList<>();

        while (store.getEnrolledCount() < course.capacity()
                && !store.getWaitlistedStudentIds().isEmpty()) {

            String nextStudentId = store.getWaitlistedStudentIds().get(0);
            store.removeWaitlistedStudent(nextStudentId);

            Student student = store.getStudent(nextStudentId);
            if (student == null || !isEligible(course, student)) {
                Enrollment existing = store.getEnrollment(nextStudentId);
                if (existing != null) {
                    store.saveEnrollment(
                            existing.withStatus(EnrollmentStatus.DROPPED)
                    );
                }
                continue;
            }

            store.addEnrolledStudent(nextStudentId);
            Enrollment existing = store.getEnrollment(nextStudentId);
            store.saveEnrollment(existing.withStatus(EnrollmentStatus.ENROLLED));
            promotedStudents.add(nextStudentId);
        }

        return List.copyOf(promotedStudents);
    }

    @Override
    public CourseResponse getCourseDetails(String courseId) {
        lock.lock();
        try {
            CourseOffering course = validateCourse(courseId);
            int enrolledCount = store.getEnrolledCount();

            return new CourseResponse(
                    course.id(),
                    course.name(),
                    course.capacity(),
                    enrolledCount,
                    course.capacity() - enrolledCount,
                    store.getEnrolledStudentIds(),
                    store.getWaitlistedStudentIds()
            );
        } finally {
            lock.unlock();
        }
    }

    @Override
    public List<String> getWaitlist(String courseId) {
        lock.lock();
        try {
            validateCourse(courseId);
            return store.getWaitlistedStudentIds();
        } finally {
            lock.unlock();
        }
    }

    @Override
    public void registerStudent(Student student) {
        lock.lock();
        try {
            store.registerStudent(student);
        } finally {
            lock.unlock();
        }
    }

    private CourseOffering validateCourse(String courseId) {
        CourseOffering course = store.getCourse();
        if (!course.id().equals(courseId)) {
            throw new ResourceNotFoundException("Course not found: " + courseId);
        }
        return course;
    }

    private Student validateStudent(String studentId) {
        Student student = store.getStudent(studentId);
        if (student == null) {
            throw new ResourceNotFoundException("Student not found: " + studentId);
        }
        return student;
    }

    private void validatePrerequisite(CourseOffering course, Student student) {
        if (!isEligible(course, student)) {
            throw new BusinessException(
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
                store.getEnrolledCount(),
                course.capacity(),
                waitlistPosition,
                List.copyOf(promotedStudents)
        );
    }
}
