package dev.gazerah.jobpipe.application;

import dev.gazerah.jobpipe.activity.ActivityEventRepository;
import dev.gazerah.jobpipe.application.dto.ApplicationCreateRequest;
import dev.gazerah.jobpipe.common.IllegalTransitionException;
import dev.gazerah.jobpipe.common.NotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JobApplicationServiceTest {

    private static final Long USER = 1L;

    @Mock
    private JobApplicationRepository repository;

    @Mock
    private ActivityEventRepository activityRepository;

    @InjectMocks
    private JobApplicationService service;

    @Test
    void createPersistsAndLogsCreationEvent() {
        ApplicationCreateRequest request = request();

        when(repository.save(any(JobApplication.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.create(USER, request);

        assertEquals("Acme", response.company());
        assertEquals(ApplicationStatus.APPLIED, response.status());
        verify(activityRepository).save(any());
    }

    @Test
    void updateStatusAppliesLegalTransitionAndLogs() {
        JobApplication application = application();
        when(repository.findByIdAndUserId(1L, USER)).thenReturn(Optional.of(application));

        service.updateStatus(USER, 1L, ApplicationStatus.SCREENING);

        assertEquals(ApplicationStatus.SCREENING, application.getStatus());
        verify(activityRepository).save(any());
    }

    @Test
    void updateStatusRejectsIllegalTransition() {
        when(repository.findByIdAndUserId(1L, USER)).thenReturn(Optional.of(application()));

        assertThrows(IllegalTransitionException.class,
                () -> service.updateStatus(USER, 1L, ApplicationStatus.OFFER));
    }

    @Test
    void updateStatusToTheSameStatusLogsNothing() {
        // The early return in changeStatus meant the transition was a no-op, but
        // the caller logged `previous -> status` unconditionally: a REJECTED ->
        // REJECTED PATCH appended a fake STATUS_CHANGED event, repeatable to spam
        // the timeline.
        JobApplication application = application();
        when(repository.findByIdAndUserId(1L, USER)).thenReturn(Optional.of(application));

        service.updateStatus(USER, 1L, ApplicationStatus.APPLIED);

        assertEquals(ApplicationStatus.APPLIED, application.getStatus());
        verify(activityRepository, never()).save(any());
    }

    @Test
    void getThrowsNotFoundForMissingApplication() {
        when(repository.findByIdAndUserId(9L, USER)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.get(USER, 9L));
    }

    private ApplicationCreateRequest request() {
        return new ApplicationCreateRequest("Acme", "Dev", null, null, null, null, null);
    }

    private JobApplication application() {
        return new JobApplication(USER, "Acme", "Dev", null, null, null, null, Instant.now());
    }
}
