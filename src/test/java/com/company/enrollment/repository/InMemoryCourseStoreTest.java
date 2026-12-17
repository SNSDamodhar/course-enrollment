package com.company.enrollment.repository;

import com.company.enrollment.config.CourseProperties;
import com.company.enrollment.model.Enrollment;
import com.company.enrollment.model.EnrollmentStatus;
import com.company.enrollment.model.Student;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InMemoryCourseStoreTest {

    private InMemoryCourseStore store;

    @BeforeEach
    void setUp() {
        store = new InMemoryCourseStore(
                new CourseProperties("JAVA101", "Java Programming", 3, "CORE_JAVA")
        );
    }

    @Test
    @DisplayName("Store initializes configured course offering")
    void should_returnConfiguredCourse_when_storeInitialized() {
        assertThat(store.getCourse().id()).isEqualTo("JAVA101");
        assertThat(store.getCourse().name()).isEqualTo("Java Programming");
        assertThat(store.getCourse().capacity()).isEqualTo(3);
        assertThat(store.getCourse().requiredPrerequisite()).isEqualTo("CORE_JAVA");
    }

    @Test
    @DisplayName("Store executes read and write callbacks under locks")
    void should_executeReadAndWriteCallbacks_when_invoked() {
        store.executeWrite(() -> store.registerStudent(new Student("STU001", "Alice", Set.of("CORE_JAVA"))));

        String name = store.executeRead(() -> store.getStudent("STU001").name());
        Integer count = store.executeWrite(() -> {
            store.addEnrolledStudent("STU001");
            return store.getEnrolledCount();
        });

        assertThat(name).isEqualTo("Alice");
        assertThat(count).isEqualTo(1);
    }

    @Test
    @DisplayName("Store manages students and rejects null student registration")
    void should_storeAndRetrieveStudents_when_validAndRejectNull() {
        Student student = new Student("STU001", "Alice", Set.of("CORE_JAVA"));
        store.registerStudent(student);

        assertThat(store.getStudent("STU001")).isEqualTo(student);
        assertThat(store.getStudent("UNKNOWN")).isNull();
        assertThatThrownBy(() -> store.registerStudent(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Student must not be null");
    }

    @Test
    @DisplayName("Store manages enrollments by composite key and rejects null enrollment")
    void should_storeAndRetrieveEnrollmentsByCompositeKey_when_validAndRejectNull() {
        Enrollment enrollment = new Enrollment("STU001", "JAVA101", EnrollmentStatus.ENROLLED, Instant.now());
        store.saveEnrollment(enrollment);

        assertThat(store.getEnrollment("JAVA101", "STU001")).isEqualTo(enrollment);
        assertThat(store.getEnrollment("OTHER101", "STU001")).isNull();
        assertThatThrownBy(() -> store.saveEnrollment(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Enrollment must not be null");
    }

    @Test
    @DisplayName("Store maintains enrolled student set and immutable snapshot")
    void should_addAndRemoveEnrolledStudents_when_updated() {
        store.addEnrolledStudent("STU001");
        store.addEnrolledStudent("STU002");
        assertThat(store.getEnrolledCount()).isEqualTo(2);
        assertThat(store.getEnrolledStudentIds()).containsExactly("STU001", "STU002");

        store.removeEnrolledStudent("STU001");
        assertThat(store.getEnrolledCount()).isEqualTo(1);
        assertThat(store.getEnrolledStudentIds()).containsExactly("STU002");
    }

    @Test
    @DisplayName("Store maintains FIFO waitlist operations, positions, and empty polling")
    void should_maintainFifoOrderAndPositions_when_waitlistManipulated() {
        assertThat(store.isWaitlistEmpty()).isTrue();
        assertThat(store.getWaitlistCount()).isZero();
        assertThat(store.pollFirstWaitlistedStudent()).isEmpty();
        assertThat(store.getWaitlistPosition("STU001")).isEqualTo(-1);

        store.addWaitlistedStudent("STU001");
        store.addWaitlistedStudent("STU002");

        assertThat(store.isWaitlistEmpty()).isFalse();
        assertThat(store.getWaitlistCount()).isEqualTo(2);
        assertThat(store.getWaitlistPosition("STU001")).isEqualTo(1);
        assertThat(store.getWaitlistPosition("STU002")).isEqualTo(2);
        assertThat(store.getWaitlistPosition("STU999")).isEqualTo(-1);
        assertThat(store.getWaitlistedStudentIds()).containsExactly("STU001", "STU002");

        assertThat(store.pollFirstWaitlistedStudent()).contains("STU001");
        assertThat(store.pollFirstWaitlistedStudent()).contains("STU002");
        assertThat(store.pollFirstWaitlistedStudent()).isEmpty();
        assertThat(store.isWaitlistEmpty()).isTrue();
    }
}
