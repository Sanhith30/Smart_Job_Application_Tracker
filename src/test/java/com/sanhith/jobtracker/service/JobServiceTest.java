package com.sanhith.jobtracker.service;

import com.sanhith.jobtracker.dto.JobDTO;
import com.sanhith.jobtracker.dto.JobRequest;
import com.sanhith.jobtracker.entity.Job;
import com.sanhith.jobtracker.entity.JobStatus;
import com.sanhith.jobtracker.entity.User;
import com.sanhith.jobtracker.exception.ResourceNotFoundException;
import com.sanhith.jobtracker.repository.JobRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * JobServiceTest — Unit tests for business logic using JUnit 5 and Mockito.
 *
 * <p>{@code @ExtendWith(MockitoExtension.class)} enables Mockito annotations.
 * This is a true UNIT test — Spring context is NOT loaded, making it run in milliseconds.
 *
 * @author Sanhith
 */
@ExtendWith(MockitoExtension.class)
class JobServiceTest {

    // 1. MOCKS: Create fake versions of the dependencies
    @Mock
    private JobRepository jobRepository;

    @Mock
    private UserService userService;

    // 2. INJECT MOCKS: Creates JobService and injects the mocks into it automatically
    @InjectMocks
    private JobService jobService;

    // Test Data
    private User mockUser;
    private Job mockJob;

    @BeforeEach
    void setUp() {
        mockUser = User.builder()
                .id(1L)
                .username("sanhith")
                .role("USER")
                .build();

        mockJob = Job.builder()
                .id(100L)
                .user(mockUser)
                .company("Google")
                .role("Backend Engineer")
                .status(JobStatus.APPLIED)
                .appliedDate(LocalDate.now())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    // ==========================================================================
    // READ Tests
    // ==========================================================================

    @Test
    void getAllJobsForUser_ShouldReturnListOfJobDTOs() {
        // Arrange (Given)
        when(jobRepository.findByUserIdOrderByAppliedDateDesc(1L))
                .thenReturn(List.of(mockJob));

        // Act (When)
        List<JobDTO> result = jobService.getAllJobsForUser(1L);

        // Assert (Then)
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("Google", result.get(0).getCompany());
        
        // Verify repository was actually called
        verify(jobRepository, times(1)).findByUserIdOrderByAppliedDateDesc(1L);
    }

    @Test
    void getJobById_WhenJobExistsAndOwnedByUser_ShouldReturnJobDTO() {
        // Arrange
        when(jobRepository.findByIdAndUserId(100L, 1L))
                .thenReturn(Optional.of(mockJob));

        // Act
        JobDTO result = jobService.getJobById(100L, 1L);

        // Assert
        assertNotNull(result);
        assertEquals("Google", result.getCompany());
        assertEquals(JobStatus.APPLIED, result.getStatus());
    }

    @Test
    void getJobById_WhenJobNotFoundOrNotOwned_ShouldThrowException() {
        // Arrange
        when(jobRepository.findByIdAndUserId(100L, 2L))
                .thenReturn(Optional.empty()); // Returns empty if different user asks

        // Act & Assert
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> jobService.getJobById(100L, 2L)
        );

        assertTrue(exception.getMessage().contains("Job not found"));
    }

    // ==========================================================================
    // WRITE Tests
    // ==========================================================================

    @Test
    void createJob_ShouldSaveAndReturnJobDTO() {
        // Arrange
        JobRequest request = JobRequest.builder()
                .company("Amazon")
                .role("SDE")
                .appliedDate(LocalDate.now())
                .build();

        when(userService.findById(1L)).thenReturn(mockUser);
        
        // When save() is called with ANY job, return mockJob (simulate DB generating ID)
        when(jobRepository.save(any(Job.class))).thenReturn(mockJob);

        // Act
        JobDTO result = jobService.createJob(request, 1L);

        // Assert
        assertNotNull(result);
        assertEquals(100L, result.getId()); // ID came from the mockJob returned by save()
        
        verify(userService, times(1)).findById(1L);
        verify(jobRepository, times(1)).save(any(Job.class));
    }

    @Test
    void deleteJob_WhenJobExists_ShouldDelete() {
        // Arrange
        when(jobRepository.existsByIdAndUserId(100L, 1L)).thenReturn(true);

        // Act
        jobService.deleteJob(100L, 1L);

        // Assert
        verify(jobRepository, times(1)).deleteById(100L);
    }

    @Test
    void deleteJob_WhenJobNotOwned_ShouldThrowExceptionAndNotDelete() {
        // Arrange
        when(jobRepository.existsByIdAndUserId(100L, 2L)).thenReturn(false);

        // Act & Assert
        assertThrows(
                ResourceNotFoundException.class,
                () -> jobService.deleteJob(100L, 2L)
        );

        // Assert deleteById was NEVER called (security check passed!)
        verify(jobRepository, never()).deleteById(anyLong());
    }
}
