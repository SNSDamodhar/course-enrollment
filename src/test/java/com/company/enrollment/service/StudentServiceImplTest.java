package com.company.enrollment.service;

import com.company.enrollment.dto.StudentRequest;
import com.company.enrollment.model.Student;
import com.company.enrollment.repository.CourseEnrollmentRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class StudentServiceImplTest {

    @Mock
    private CourseEnrollmentRepository repository;

    @InjectMocks
    private StudentServiceImpl studentService;

    @Test
    @DisplayName("Registers or updates a student from StudentRequest under write lock")
    void should_registerOrUpdateStudent_when_validRequestProvided() {
        doAnswer(inv -> {
            ((Runnable) inv.getArgument(0)).run();
            return null;
        }).when(repository).executeWrite(any(Runnable.class));

        StudentRequest request = new StudentRequest(" Alice ", Set.of("CORE_JAVA"));

        studentService.registerOrUpdateStudent(" STU001 ", request);

        ArgumentCaptor<Student> captor = ArgumentCaptor.forClass(Student.class);
        verify(repository).registerStudent(captor.capture());
        assertThat(captor.getValue().id()).isEqualTo("STU001");
        assertThat(captor.getValue().name()).isEqualTo("Alice");
        assertThat(captor.getValue().completedPrerequisites()).containsExactly("CORE_JAVA");
    }

    @Test
    @DisplayName("Rejects null StudentRequest when registering or updating student")
    void should_throwNullPointerException_when_studentRequestIsNull() {
        assertThatThrownBy(() -> studentService.registerOrUpdateStudent("STU001", null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Student request must not be null");

        verifyNoInteractions(repository);
    }

    @Test
    @DisplayName("Rejects null Student domain object when registering student")
    void should_throwNullPointerException_when_studentDomainObjectIsNull() {
        assertThatThrownBy(() -> studentService.registerStudent(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Student must not be null");

        verifyNoInteractions(repository);
    }
}
