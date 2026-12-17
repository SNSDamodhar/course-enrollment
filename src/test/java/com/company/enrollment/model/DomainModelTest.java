package com.company.enrollment.model;

import com.company.enrollment.dto.CourseResponse;
import com.company.enrollment.dto.EnrollmentRequest;
import com.company.enrollment.dto.EnrollmentResponse;
import com.company.enrollment.dto.StudentRequest;
import com.company.enrollment.dto.WaitlistResponse;
import com.company.enrollment.exception.ApiError;
import com.company.enrollment.exception.BusinessException;
import com.company.enrollment.exception.ResourceNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DomainModelTest {

    @Test
    @DisplayName("CourseOffering trims valid fields and initializes cleanly")
    void should_trimFieldsAndCreateCourseOffering_when_validInputsProvided() {
        CourseOffering course = new CourseOffering(" JAVA101 ", " Java Programming ", 3, " CORE_JAVA ");

        assertThat(course.id()).isEqualTo("JAVA101");
        assertThat(course.name()).isEqualTo("Java Programming");
        assertThat(course.capacity()).isEqualTo(3);
        assertThat(course.requiredPrerequisite()).isEqualTo("CORE_JAVA");
    }

    @Test
    @DisplayName("CourseOffering rejects null or blank ID")
    void should_throwIllegalArgumentException_when_courseIdIsNullOrBlank() {
        assertThatThrownBy(() -> new CourseOffering(null, "Java", 3, "CORE_JAVA"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Course ID is required");

        assertThatThrownBy(() -> new CourseOffering("   ", "Java", 3, "CORE_JAVA"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Course ID is required");
    }

    @Test
    @DisplayName("CourseOffering rejects null or blank name")
    void should_throwIllegalArgumentException_when_courseNameIsNullOrBlank() {
        assertThatThrownBy(() -> new CourseOffering("JAVA101", null, 3, "CORE_JAVA"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Course name is required");

        assertThatThrownBy(() -> new CourseOffering("JAVA101", "  ", 3, "CORE_JAVA"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Course name is required");
    }

    @Test
    @DisplayName("CourseOffering rejects zero or negative capacity")
    void should_throwIllegalArgumentException_when_courseCapacityIsNotPositive() {
        assertThatThrownBy(() -> new CourseOffering("JAVA101", "Java", 0, "CORE_JAVA"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Course capacity must be greater than zero");

        assertThatThrownBy(() -> new CourseOffering("JAVA101", "Java", -5, "CORE_JAVA"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Course capacity must be greater than zero");
    }

    @Test
    @DisplayName("CourseOffering rejects null or blank required prerequisite")
    void should_throwIllegalArgumentException_when_requiredPrerequisiteIsNullOrBlank() {
        assertThatThrownBy(() -> new CourseOffering("JAVA101", "Java", 3, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Required prerequisite is mandatory");

        assertThatThrownBy(() -> new CourseOffering("JAVA101", "Java", 3, "  "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Required prerequisite is mandatory");
    }

    @Test
    @DisplayName("Student trims ID, name, and prerequisites into an immutable set")
    void should_trimFieldsAndCopyPrerequisites_when_validStudentCreated() {
        Student student = new Student(" STU001 ", " Alice ", Set.of(" CORE_JAVA ", "GIT"));

        assertThat(student.id()).isEqualTo("STU001");
        assertThat(student.name()).isEqualTo("Alice");
        assertThat(student.completedPrerequisites()).containsExactlyInAnyOrder("CORE_JAVA", "GIT");
    }

    @Test
    @DisplayName("Student defaults null prerequisites to an empty immutable set")
    void should_defaultToEmptySet_when_studentPrerequisitesAreNull() {
        Student student = new Student("STU001", "Alice", null);

        assertThat(student.completedPrerequisites()).isEmpty();
    }

    @Test
    @DisplayName("Student rejects null or blank ID and name")
    void should_throwIllegalArgumentException_when_studentIdOrNameIsInvalid() {
        assertThatThrownBy(() -> new Student(null, "Alice", Set.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Student ID is required");

        assertThatThrownBy(() -> new Student("  ", "Alice", Set.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Student ID is required");

        assertThatThrownBy(() -> new Student("STU001", null, Set.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Student name is required");

        assertThatThrownBy(() -> new Student("STU001", "   ", Set.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Student name is required");
    }

    @Test
    @DisplayName("Student rejects null or blank elements inside prerequisites set")
    void should_throwIllegalArgumentException_when_prerequisitesContainNullOrBlank() {
        Set<String> withNull = new HashSet<>();
        withNull.add("CORE_JAVA");
        withNull.add(null);

        assertThatThrownBy(() -> new Student("STU001", "Alice", withNull))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Prerequisites must not contain null or blank values");

        assertThatThrownBy(() -> new Student("STU001", "Alice", Set.of("  ")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Prerequisites must not contain null or blank values");
    }

    @Test
    @DisplayName("Enrollment sets updatedAt equal to createdAt on creation and refreshes updatedAt on status change")
    void should_trackCreatedAndUpdatedTimestamps_when_enrollmentTransitionsStatus() {
        Instant createdAt = Instant.parse("2026-01-01T00:00:00Z");
        Enrollment initial = new Enrollment("STU001", "JAVA101", EnrollmentStatus.WAITLISTED, createdAt);

        assertThat(initial.createdAt()).isEqualTo(createdAt);
        assertThat(initial.updatedAt()).isEqualTo(createdAt);

        Enrollment promoted = initial.withStatus(EnrollmentStatus.ENROLLED);

        assertThat(promoted.status()).isEqualTo(EnrollmentStatus.ENROLLED);
        assertThat(promoted.createdAt()).isEqualTo(createdAt);
        assertThat(promoted.updatedAt()).isAfter(createdAt);
        assertThat(EnrollmentStatus.values()).containsExactly(
                EnrollmentStatus.ENROLLED, EnrollmentStatus.WAITLISTED, EnrollmentStatus.DROPPED
        );
    }

    @Test
    @DisplayName("EnrollmentKey trims fields and rejects null or blank courseId and studentId")
    void should_validateAndTrimFields_when_creatingEnrollmentKey() {
        EnrollmentKey key = new EnrollmentKey(" JAVA101 ", " STU001 ");
        assertThat(key.courseId()).isEqualTo("JAVA101");
        assertThat(key.studentId()).isEqualTo("STU001");

        assertThatThrownBy(() -> new EnrollmentKey(null, "STU001"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Course ID is required");
        assertThatThrownBy(() -> new EnrollmentKey("  ", "STU001"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Course ID is required");
        assertThatThrownBy(() -> new EnrollmentKey("JAVA101", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Student ID is required");
        assertThatThrownBy(() -> new EnrollmentKey("JAVA101", "  "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Student ID is required");
    }

    @Test
    @DisplayName("Exceptions and DTOs expose expected properties")
    void should_exposeConfiguredFields_when_exceptionsAndDtosConstructed() {
        BusinessException defaultBiz = new BusinessException("Conflict occurred");
        assertThat(defaultBiz.getStatus()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(defaultBiz.getErrorCode()).isEqualTo("BUSINESS_RULE_VIOLATION");
        assertThat(defaultBiz.getMessage()).isEqualTo("Conflict occurred");

        BusinessException customBiz = new BusinessException(
                HttpStatus.UNPROCESSABLE_ENTITY, "PREREQUISITE_NOT_MET", "Missing prereq"
        );
        assertThat(customBiz.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(customBiz.getErrorCode()).isEqualTo("PREREQUISITE_NOT_MET");

        ResourceNotFoundException notFound = new ResourceNotFoundException("Missing");
        assertThat(notFound.getMessage()).isEqualTo("Missing");

        Instant now = Instant.now();
        ApiError apiError = new ApiError(now, 400, "Bad Request", "VALIDATION_ERROR", "msg", "/api");
        assertThat(apiError.code()).isEqualTo("VALIDATION_ERROR");

        CourseResponse courseResponse = new CourseResponse(
                "JAVA101", "Java", 3, 1, 2, List.of("STU001"), List.of()
        );
        EnrollmentRequest enrollmentRequest = new EnrollmentRequest("STU001");
        EnrollmentResponse enrollmentResponse = new EnrollmentResponse(
                "JAVA101", "STU001", EnrollmentStatus.ENROLLED, "ok", 1, 3, null, List.of()
        );
        StudentRequest studentRequest = new StudentRequest("Alice", Set.of("CORE_JAVA"));
        WaitlistResponse waitlistResponse = new WaitlistResponse("JAVA101", 1, List.of("STU004"));

        assertThat(courseResponse.availableSeats()).isEqualTo(2);
        assertThat(enrollmentRequest.studentId()).isEqualTo("STU001");
        assertThat(enrollmentResponse.status()).isEqualTo(EnrollmentStatus.ENROLLED);
        assertThat(studentRequest.name()).isEqualTo("Alice");
        assertThat(waitlistResponse.waitlistCount()).isEqualTo(1);
    }
}
