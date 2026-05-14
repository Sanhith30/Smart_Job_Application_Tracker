package com.sanhith.jobtracker.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sanhith.jobtracker.dto.JobDTO;
import com.sanhith.jobtracker.dto.JobRequest;
import com.sanhith.jobtracker.entity.JobStatus;
import com.sanhith.jobtracker.service.AiFeedbackService;
import com.sanhith.jobtracker.service.JobService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * JobControllerTest — Integration test for the REST API using MockMvc.
 *
 * <p>{@code @WebMvcTest} only loads the web layer (Controllers, Filters), NOT the full application.
 * It's much faster than @SpringBootTest.
 *
 * <p>{@code @WithMockUser} bypasses the JWT filter and injects a fake authenticated user
 * directly into the Spring Security context for the test.
 *
 * @author Sanhith
 */
@WebMvcTest(JobController.class)
@AutoConfigureMockMvc(addFilters = false) // Disables our custom JwtAuthFilter for these tests
class JobControllerTest {

    @Autowired
    private MockMvc mockMvc;

    // Jackson ObjectMapper to convert objects to/from JSON strings
    @Autowired
    private ObjectMapper objectMapper;

    // @MockBean tells Spring to put a Mockito mock into the ApplicationContext
    // instead of trying to load the real JobService (which requires a DB).
    @MockBean
    private JobService jobService;

    @MockBean
    private AiFeedbackService aiFeedbackService;

    // Mock beans required by SecurityConfig during @WebMvcTest
    @MockBean
    private com.sanhith.jobtracker.config.JwtAuthFilter jwtAuthFilter;

    @MockBean
    private com.sanhith.jobtracker.service.UserService userService;

    private JobDTO mockJobDTO;

    @BeforeEach
    void setUp() {
        mockJobDTO = JobDTO.builder()
                .id(1L)
                .company("Microsoft")
                .role("Frontend Dev")
                .status(JobStatus.INTERVIEW)
                .statusDisplayName("Interview")
                .appliedDate(LocalDate.now())
                .userId(1L)
                .build();
    }

    @Test
    @WithMockUser(username = "sanhith") // Fakes the @AuthenticationPrincipal
    void getAllJobs_ShouldReturn200AndList() throws Exception {
        // Arrange
        // We mock getUserIdByUsername to return 1L when "sanhith" is passed
        when(jobService.getUserIdByUsername("sanhith")).thenReturn(1L);
        when(jobService.getAllJobsForUser(1L)).thenReturn(List.of(mockJobDTO));

        // Act & Assert
        mockMvc.perform(get("/api/jobs")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].company").value("Microsoft"))
                .andExpect(jsonPath("$[0].status").value("INTERVIEW"));
    }

    @Test
    @WithMockUser(username = "sanhith")
    void createJob_WhenValidRequest_ShouldReturn201Created() throws Exception {
        // Arrange
        JobRequest request = JobRequest.builder()
                .company("Microsoft")
                .role("Frontend Dev")
                .appliedDate(LocalDate.now())
                .build();

        when(jobService.getUserIdByUsername("sanhith")).thenReturn(1L);
        when(jobService.createJob(any(JobRequest.class), eq(1L))).thenReturn(mockJobDTO);

        // Act & Assert
        mockMvc.perform(post("/api/jobs")
                .contentType(MediaType.APPLICATION_JSON)
                // Convert the DTO to a JSON string
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.company").value("Microsoft"));
    }

    @Test
    @WithMockUser(username = "sanhith")
    void createJob_WhenCompanyIsBlank_ShouldReturn400BadRequest() throws Exception {
        // Arrange
        // Invalid request: company is blank (violates @NotBlank)
        JobRequest request = JobRequest.builder()
                .company("") 
                .role("Frontend Dev")
                .appliedDate(LocalDate.now())
                .build();

        // Act & Assert
        mockMvc.perform(post("/api/jobs")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest()) // Handled by GlobalExceptionHandler
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.errors.company").exists());
    }
}
