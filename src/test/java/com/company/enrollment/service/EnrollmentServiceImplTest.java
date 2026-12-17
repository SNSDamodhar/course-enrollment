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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EnrollmentServiceImplTest {

    private static final CourseOffering COURSE = new CourseOffering(
            "JAVA101", "Java Programming", 2, "CORE_JAVA"
    );

    @Mock
    private CourseEnrollmentRepository repository;

    @InjectMocks
    private EnrollmentServiceImpl enrollmentService;

    @BeforeEach
    void setUpLocks() {
        lenient().when(repository.executeWrite(any(Supplier.class)))
                .thenAnswer(inv -> ((Supplier<?>) inv.getArgument(0)).get());
        lenient().when(repository.executeRead(any(Supplier.class)))
                .thenAnswer(inv -> ((Supplier<?>) inv.getArgument(0)).get());
        lenient().when(repository.getCourse()).thenReturn(COURSE);
    }

    @Test
    @DisplayName("Enrolls eligible student immediately when seats are available and waitlist is empty")
    void should_enrollStudent_when_capacityAvailableAndPrerequisiteMet() {
        Student alice = new Student("STU001", "Alice", Set.of("CORE_JAVA"));
        when(repository.getStudent("STU001")).thenReturn(alice);
        when(repository.getEnrollment("JAVA101", "STU001")).thenReturn(null);
        when(repository.getEnrolledCount()).thenReturn(0, 1);
        when(repository.isWaitlistEmpty()).thenReturn(true);

        EnrollmentResponse response = enrollmentService.enrollStudent(" JAVA101 ", " STU001 ");

        assertThat(response.courseId()).isEqualTo("JAVA101");
        assertThat(response.studentId()).isEqualTo("STU001");
        assertThat(response.status()).isEqualTo(EnrollmentStatus.ENROLLED);
        assertThat(response.message()).isEqualTo("Enrollment successful");
        assertThat(response.waitlistPosition()).isNull();
        assertThat(response.enrolledCount()).isEqualTo(1);
        assertThat(response.promotedStudentIds()).isEmpty();
        verify(repository).addEnrolledStudent("STU001");
        verify(repository).saveEnrollment(any(Enrollment.class));
    }

    @Test
    @DisplayName("Allows previously dropped student to re-enroll when eligible")
    void should_reEnrollStudent_when_previousEnrollmentWasDropped() {
        Student alice = new Student("STU001", "Alice", Set.of("CORE_JAVA"));
        Enrollment dropped = new Enrollment("STU001", "JAVA101", EnrollmentStatus.DROPPED, Instant.now());
        when(repository.getStudent("STU001")).thenReturn(alice);
        when(repository.getEnrollment("JAVA101", "STU001")).thenReturn(dropped);
        when(repository.getEnrolledCount()).thenReturn(1, 2);
        when(repository.isWaitlistEmpty()).thenReturn(true);

        EnrollmentResponse response = enrollmentService.enrollStudent("JAVA101", "STU001");

        assertThat(response.status()).isEqualTo(EnrollmentStatus.ENROLLED);
        verify(repository).addEnrolledStudent("STU001");
    }

    @Test
    @DisplayName("Adds eligible student to waitlist when course is at full capacity")
    void should_waitlistStudent_when_courseIsFullAndPrerequisiteMet() {
        Student charlie = new Student("STU003", "Charlie", Set.of("CORE_JAVA"));
        when(repository.getStudent("STU003")).thenReturn(charlie);
        when(repository.getEnrollment("JAVA101", "STU003")).thenReturn(null);
        when(repository.getEnrolledCount()).thenReturn(2);
        when(repository.getWaitlistCount()).thenReturn(1);

        EnrollmentResponse response = enrollmentService.enrollStudent("JAVA101", "STU003");

        assertThat(response.status()).isEqualTo(EnrollmentStatus.WAITLISTED);
        assertThat(response.waitlistPosition()).isEqualTo(1);
        assertThat(response.message()).isEqualTo("Course is full. Student added to waitlist");
        verify(repository).addWaitlistedStudent("STU003");
        verify(repository, never()).addEnrolledStudent("STU003");
    }

    @Test
    @DisplayName("Rejects enrollment when course has seats open while waitlist is unexpectedly non-empty")
    void should_throwIllegalStateException_when_seatsAvailableWithNonEmptyWaitlist() {
        Student alice = new Student("STU001", "Alice", Set.of("CORE_JAVA"));
        when(repository.getStudent("STU001")).thenReturn(alice);
        when(repository.getEnrollment("JAVA101", "STU001")).thenReturn(null);
        when(repository.getEnrolledCount()).thenReturn(1);
        when(repository.isWaitlistEmpty()).thenReturn(false);

        assertThatThrownBy(() -> enrollmentService.enrollStudent("JAVA101", "STU001"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Course capacity and waitlist state are inconsistent");
    }

    @Test
    @DisplayName("Rejects duplicate enrollment when student is already enrolled")
    void should_throwAlreadyEnrolledException_when_studentAlreadyEnrolled() {
        Student alice = new Student("STU001", "Alice", Set.of("CORE_JAVA"));
        when(repository.getStudent("STU001")).thenReturn(alice);
        when(repository.getEnrollment("JAVA101", "STU001"))
                .thenReturn(new Enrollment("STU001", "JAVA101", EnrollmentStatus.ENROLLED, Instant.now()));

        assertThatThrownBy(() -> enrollmentService.enrollStudent("JAVA101", "STU001"))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException biz = (BusinessException) ex;
                    assertThat(biz.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(biz.getErrorCode()).isEqualTo("ALREADY_ENROLLED");
                });
    }

    @Test
    @DisplayName("Rejects duplicate enrollment with position when student is already waitlisted")
    void should_throwAlreadyWaitlistedException_when_studentAlreadyWaitlisted() {
        Student charlie = new Student("STU003", "Charlie", Set.of("CORE_JAVA"));
        when(repository.getStudent("STU003")).thenReturn(charlie);
        when(repository.getEnrollment("JAVA101", "STU003"))
                .thenReturn(new Enrollment("STU003", "JAVA101", EnrollmentStatus.WAITLISTED, Instant.now()));
        when(repository.getWaitlistPosition("STU003")).thenReturn(2);

        assertThatThrownBy(() -> enrollmentService.enrollStudent("JAVA101", "STU003"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Student is already on the waitlist at position 2")
                .satisfies(ex -> {
                    BusinessException biz = (BusinessException) ex;
                    assertThat(biz.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(biz.getErrorCode()).isEqualTo("ALREADY_WAITLISTED");
                });
    }

    @Test
    @DisplayName("Rejects enrollment with 422 when student lacks required prerequisite")
    void should_throwPrerequisiteNotMetException_when_studentLacksPrerequisite() {
        Student emma = new Student("STU005", "Emma", Set.of());
        when(repository.getStudent("STU005")).thenReturn(emma);
        when(repository.getEnrollment("JAVA101", "STU005")).thenReturn(null);

        assertThatThrownBy(() -> enrollmentService.enrollStudent("JAVA101", "STU005"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Student does not satisfy the required prerequisite: CORE_JAVA")
                .satisfies(ex -> {
                    BusinessException biz = (BusinessException) ex;
                    assertThat(biz.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
                    assertThat(biz.getErrorCode()).isEqualTo("PREREQUISITE_NOT_MET");
                });
    }

    @Test
    @DisplayName("Rejects null or blank courseId and studentId inputs")
    void should_throwIllegalArgumentException_when_courseOrStudentIdIsNullOrBlank() {
        assertThatThrownBy(() -> enrollmentService.enrollStudent(null, "STU001"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Course ID is required");

        assertThatThrownBy(() -> enrollmentService.enrollStudent("JAVA101", "   "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Student ID is required");
    }

    @Test
    @DisplayName("Throws ResourceNotFoundException when course or student does not exist")
    void should_throwResourceNotFoundException_when_courseOrStudentMissing() {
        assertThatThrownBy(() -> enrollmentService.enrollStudent("UNKNOWN_COURSE", "STU001"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Course not found: UNKNOWN_COURSE");

        when(repository.getStudent("UNKNOWN_STU")).thenReturn(null);
        assertThatThrownBy(() -> enrollmentService.enrollStudent("JAVA101", "UNKNOWN_STU"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Student not found: UNKNOWN_STU");
    }

    @Test
    @DisplayName("Drops enrolled student and promotes earliest eligible waitlisted student while skipping ineligible ones")
    void should_dropAndPromoteNextEligibleStudent_when_ineligibleAndMissingWaitlistEntriesPreceded() {
        Student alice = new Student("STU001", "Alice", Set.of("CORE_JAVA"));
        Student ineligible = new Student("STU005", "Emma", Set.of());
        Student eligible = new Student("STU004", "David", Set.of("CORE_JAVA"));

        Enrollment aliceEnrollment = new Enrollment("STU001", "JAVA101", EnrollmentStatus.ENROLLED, Instant.now());
        Enrollment emmaEnrollment = new Enrollment("STU005", "JAVA101", EnrollmentStatus.WAITLISTED, Instant.now());
        Enrollment davidEnrollment = new Enrollment("STU004", "JAVA101", EnrollmentStatus.WAITLISTED, Instant.now());

        when(repository.getStudent("STU001")).thenReturn(alice);
        when(repository.getEnrollment("JAVA101", "STU001")).thenReturn(aliceEnrollment);
        when(repository.getEnrolledCount()).thenReturn(1, 1, 1, 1, 2);

        // Waitlist polls: 1) missing enrollment record, 2) null student, 3) ineligible student, 4) eligible student
        when(repository.pollFirstWaitlistedStudent())
                .thenReturn(Optional.of("ORPHAN"))
                .thenReturn(Optional.of("MISSING_STU"))
                .thenReturn(Optional.of("STU005"))
                .thenReturn(Optional.of("STU004"));

        when(repository.getEnrollment("JAVA101", "ORPHAN")).thenReturn(null);
        when(repository.getEnrollment("JAVA101", "MISSING_STU"))
                .thenReturn(new Enrollment("MISSING_STU", "JAVA101", EnrollmentStatus.WAITLISTED, Instant.now()));
        when(repository.getStudent("MISSING_STU")).thenReturn(null);

        when(repository.getEnrollment("JAVA101", "STU005")).thenReturn(emmaEnrollment);
        when(repository.getStudent("STU005")).thenReturn(ineligible);

        when(repository.getEnrollment("JAVA101", "STU004")).thenReturn(davidEnrollment);
        when(repository.getStudent("STU004")).thenReturn(eligible);

        EnrollmentResponse response = enrollmentService.dropStudent("JAVA101", "STU001");

        assertThat(response.status()).isEqualTo(EnrollmentStatus.DROPPED);
        assertThat(response.promotedStudentIds()).containsExactly("STU004");
        verify(repository).removeEnrolledStudent("STU001");
        verify(repository).addEnrolledStudent("STU004");

        ArgumentCaptor<Enrollment> savedCaptor = ArgumentCaptor.forClass(Enrollment.class);
        verify(repository, org.mockito.Mockito.times(4)).saveEnrollment(savedCaptor.capture());
        assertThat(savedCaptor.getAllValues())
                .extracting(Enrollment::studentId, Enrollment::status)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("STU001", EnrollmentStatus.DROPPED),
                        org.assertj.core.groups.Tuple.tuple("MISSING_STU", EnrollmentStatus.DROPPED),
                        org.assertj.core.groups.Tuple.tuple("STU005", EnrollmentStatus.DROPPED),
                        org.assertj.core.groups.Tuple.tuple("STU004", EnrollmentStatus.ENROLLED)
                );
    }

    @Test
    @DisplayName("Drops enrolled student cleanly when waitlist is empty")
    void should_dropStudentWithoutPromotions_when_waitlistIsEmpty() {
        Student alice = new Student("STU001", "Alice", Set.of("CORE_JAVA"));
        when(repository.getStudent("STU001")).thenReturn(alice);
        when(repository.getEnrollment("JAVA101", "STU001"))
                .thenReturn(new Enrollment("STU001", "JAVA101", EnrollmentStatus.ENROLLED, Instant.now()));
        when(repository.getEnrolledCount()).thenReturn(1);
        when(repository.pollFirstWaitlistedStudent()).thenReturn(Optional.empty());

        EnrollmentResponse response = enrollmentService.dropStudent("JAVA101", "STU001");

        assertThat(response.status()).isEqualTo(EnrollmentStatus.DROPPED);
        assertThat(response.promotedStudentIds()).isEmpty();
    }

    @Test
    @DisplayName("Rejects drop when student does not exist")
    void should_throwResourceNotFoundException_when_droppingUnknownStudent() {
        when(repository.getStudent("UNKNOWN")).thenReturn(null);

        assertThatThrownBy(() -> enrollmentService.dropStudent("JAVA101", "UNKNOWN"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Student not found: UNKNOWN");
    }

    @Test
    @DisplayName("Rejects drop when student has no enrollment record, already dropped, or is waitlisted")
    void should_throwSpecificBusinessExceptions_when_dropStateIsInvalid() {
        Student alice = new Student("STU001", "Alice", Set.of("CORE_JAVA"));
        when(repository.getStudent("STU001")).thenReturn(alice);

        when(repository.getEnrollment("JAVA101", "STU001")).thenReturn(null);
        assertThatThrownBy(() -> enrollmentService.dropStudent("JAVA101", "STU001"))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo("ENROLLMENT_NOT_FOUND"));

        when(repository.getEnrollment("JAVA101", "STU001"))
                .thenReturn(new Enrollment("STU001", "JAVA101", EnrollmentStatus.DROPPED, Instant.now()));
        assertThatThrownBy(() -> enrollmentService.dropStudent("JAVA101", "STU001"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Student has already dropped this course")
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo("ALREADY_DROPPED"));

        when(repository.getEnrollment("JAVA101", "STU001"))
                .thenReturn(new Enrollment("STU001", "JAVA101", EnrollmentStatus.WAITLISTED, Instant.now()));
        assertThatThrownBy(() -> enrollmentService.dropStudent("JAVA101", "STU001"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Only enrolled students can drop this course")
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo("NOT_ENROLLED"));
    }

    @Test
    @DisplayName("Returns course details and waitlist snapshots under read lock")
    void should_returnCourseDetailsAndWaitlist_when_courseExists() {
        when(repository.getEnrolledCount()).thenReturn(2);
        when(repository.getEnrolledStudentIds()).thenReturn(List.of("STU001", "STU002"));
        when(repository.getWaitlistedStudentIds()).thenReturn(List.of("STU003"));

        CourseResponse courseDetails = enrollmentService.getCourseDetails("JAVA101");
        WaitlistResponse waitlist = enrollmentService.getWaitlist("JAVA101");

        assertThat(courseDetails.courseId()).isEqualTo("JAVA101");
        assertThat(courseDetails.enrolledCount()).isEqualTo(2);
        assertThat(courseDetails.availableSeats()).isEqualTo(0);
        assertThat(courseDetails.enrolledStudents()).containsExactly("STU001", "STU002");
        assertThat(courseDetails.waitlistedStudents()).containsExactly("STU003");

        assertThat(waitlist.courseId()).isEqualTo("JAVA101");
        assertThat(waitlist.waitlistCount()).isEqualTo(1);
        assertThat(waitlist.waitlistedStudents()).containsExactly("STU003");
    }
}
