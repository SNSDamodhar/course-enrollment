package com.company.enrollment.controller;

import com.company.enrollment.dto.CourseResponse;
import com.company.enrollment.dto.EnrollmentResponse;
import com.company.enrollment.dto.StudentRequest;
import com.company.enrollment.dto.WaitlistResponse;
import com.company.enrollment.exception.ApiError;
import com.company.enrollment.exception.BusinessException;
import com.company.enrollment.exception.GlobalExceptionHandler;
import com.company.enrollment.exception.ResourceNotFoundException;
import com.company.enrollment.model.EnrollmentStatus;
import com.company.enrollment.service.EnrollmentService;
import com.company.enrollment.service.StudentService;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
        CourseController.class,
        EnrollmentController.class,
        StudentController.class
})
@Import(GlobalExceptionHandler.class)
class EnrollmentApiWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EnrollmentService enrollmentService;

    @MockitoBean
    private StudentService studentService;

    @Test
    @DisplayName("GET course returns 200 OK with course details")
    void should_returnCourseDetails_when_getCourseCalled() throws Exception {
        when(enrollmentService.getCourseDetails("JAVA101")).thenReturn(
                new CourseResponse("JAVA101", "Java Programming", 3, 1, 2, List.of("STU001"), List.of())
        );

        mockMvc.perform(get("/api/v1/courses/JAVA101"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.courseId").value("JAVA101"))
                .andExpect(jsonPath("$.availableSeats").value(2));
    }

    @Test
    @DisplayName("GET waitlist returns 200 OK with structured WaitlistResponse")
    void should_returnWaitlistResponse_when_getWaitlistCalled() throws Exception {
        when(enrollmentService.getWaitlist("JAVA101")).thenReturn(
                new WaitlistResponse("JAVA101", 1, List.of("STU004"))
        );

        mockMvc.perform(get("/api/v1/courses/JAVA101/waitlist"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.courseId").value("JAVA101"))
                .andExpect(jsonPath("$.waitlistCount").value(1))
                .andExpect(jsonPath("$.waitlistedStudents[0]").value("STU004"));
    }

    @Test
    @DisplayName("POST enrollment returns 201 Created with Location header and omits null waitlistPosition")
    void should_returnCreatedWithLocation_when_studentEnrolled() throws Exception {
        when(enrollmentService.enrollStudent("JAVA101", "STU001")).thenReturn(
                new EnrollmentResponse(
                        "JAVA101", "STU001", EnrollmentStatus.ENROLLED,
                        "Enrollment successful", 1, 3, null, List.of()
                )
        );

        mockMvc.perform(post("/api/v1/courses/JAVA101/enrollments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":\"STU001\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/v1/courses/JAVA101/enrollments/STU001"))
                .andExpect(jsonPath("$.status").value("ENROLLED"))
                .andExpect(jsonPath("$.waitlistPosition").doesNotExist());
    }

    @Test
    @DisplayName("DELETE enrollment returns 200 OK with promoted students")
    void should_returnOkWithPromotions_when_studentDropped() throws Exception {
        when(enrollmentService.dropStudent("JAVA101", "STU001")).thenReturn(
                new EnrollmentResponse(
                        "JAVA101", "STU001", EnrollmentStatus.DROPPED,
                        "Student dropped successfully", 3, 3, null, List.of("STU004")
                )
        );

        mockMvc.perform(delete("/api/v1/courses/JAVA101/enrollments/STU001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DROPPED"))
                .andExpect(jsonPath("$.promotedStudentIds[0]").value("STU004"));
    }

    @Test
    @DisplayName("PUT student returns 204 No Content and delegates to StudentService")
    void should_returnNoContent_when_studentRegisteredOrUpdated() throws Exception {
        mockMvc.perform(put("/api/v1/students/STU006")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Frank\",\"completedPrerequisites\":[\"CORE_JAVA\"]}"))
                .andExpect(status().isNoContent());

        verify(studentService).registerOrUpdateStudent(eq("STU006"), any(StudentRequest.class));
    }

    @Test
    @DisplayName("Returns 404 Not Found when ResourceNotFoundException is thrown")
    void should_returnNotFound_when_resourceNotFoundExceptionThrown() throws Exception {
        when(enrollmentService.getCourseDetails("UNKNOWN"))
                .thenThrow(new ResourceNotFoundException("Course not found: UNKNOWN"));

        mockMvc.perform(get("/api/v1/courses/UNKNOWN"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"))
                .andExpect(jsonPath("$.path").value("/api/v1/courses/UNKNOWN"));
    }

    @Test
    @DisplayName("Returns 422 Unprocessable Entity when prerequisite BusinessException is thrown")
    void should_returnUnprocessableEntity_when_prerequisiteNotMet() throws Exception {
        when(enrollmentService.enrollStudent("JAVA101", "STU005"))
                .thenThrow(new BusinessException(
                        HttpStatus.UNPROCESSABLE_ENTITY,
                        "PREREQUISITE_NOT_MET",
                        "Student does not satisfy the required prerequisite: CORE_JAVA"
                ));

        mockMvc.perform(post("/api/v1/courses/JAVA101/enrollments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":\"STU005\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("PREREQUISITE_NOT_MET"));
    }

    @Test
    @DisplayName("Returns 400 Bad Request for invalid request body fields and null prerequisite items")
    void should_returnBadRequest_when_requestBodyValidationFails() throws Exception {
        mockMvc.perform(post("/api/v1/courses/JAVA101/enrollments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":\"  \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        mockMvc.perform(put("/api/v1/students/STU006")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"completedPrerequisites\":[\"CORE_JAVA\",null]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    @DisplayName("Returns 400 Bad Request when path variable fails @NotBlank constraint")
    void should_returnBadRequest_when_pathVariableIsBlank() throws Exception {
        mockMvc.perform(get("/api/v1/courses/   "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    @DisplayName("Returns 400 Bad Request when IllegalArgumentException is thrown")
    void should_returnBadRequest_when_illegalArgumentExceptionThrown() throws Exception {
        doThrow(new IllegalArgumentException("Invalid student data"))
                .when(studentService).registerOrUpdateStudent(eq("STU006"), any(StudentRequest.class));

        mockMvc.perform(put("/api/v1/students/STU006")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Frank\",\"completedPrerequisites\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_ARGUMENT"))
                .andExpect(jsonPath("$.message").value("Invalid student data"));
    }

    @Test
    @DisplayName("Returns 400 Bad Request when JSON body is malformed")
    void should_returnBadRequest_when_jsonBodyIsMalformed() throws Exception {
        mockMvc.perform(post("/api/v1/courses/JAVA101/enrollments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    @DisplayName("Returns 405 Method Not Allowed and 404 Endpoint Not Found for unsupported routes")
    void should_returnMethodNotAllowedAndEndpointNotFound_when_invalidRouteInvoked() throws Exception {
        mockMvc.perform(patch("/api/v1/courses/JAVA101"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));

        mockMvc.perform(get("/api/v1/unknown-endpoint"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ENDPOINT_NOT_FOUND"));
    }

    @Test
    @DisplayName("Returns 500 Internal Server Error with sanitized message on unexpected exception")
    void should_returnInternalServerError_when_unexpectedExceptionThrown() throws Exception {
        when(enrollmentService.getCourseDetails("JAVA101"))
                .thenThrow(new RuntimeException("Simulated failure"));

        mockMvc.perform(get("/api/v1/courses/JAVA101"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.message").value("An unexpected error occurred"));
    }

    @Test
    @DisplayName("GlobalExceptionHandler uses fallback messages when validation error lists are empty")
    void should_useDefaultMessages_when_validationCollectionsAreEmpty() throws Exception {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/test");

        MethodParameter param = new MethodParameter(
                CourseController.class.getMethod("getCourse", String.class), 0
        );
        MethodArgumentNotValidException emptyFieldException = new MethodArgumentNotValidException(
                param, new BeanPropertyBindingResult(new Object(), "target")
        );
        ResponseEntity<ApiError> fieldResponse = handler.handleValidationException(emptyFieldException, request);
        assertThat(fieldResponse.getBody()).isNotNull();
        assertThat(fieldResponse.getBody().message()).isEqualTo("Invalid request");

        ConstraintViolationException emptyConstraintException = new ConstraintViolationException(Set.of());
        ResponseEntity<ApiError> constraintResponse = handler.handleConstraintViolation(emptyConstraintException, request);
        assertThat(constraintResponse.getBody()).isNotNull();
        assertThat(constraintResponse.getBody().message()).isEqualTo("Constraint violation");
    }
}
