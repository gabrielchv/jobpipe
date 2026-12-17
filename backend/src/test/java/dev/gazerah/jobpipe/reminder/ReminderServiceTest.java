package dev.gazerah.jobpipe.reminder;

import dev.gazerah.jobpipe.activity.ActivityEventRepository;
import dev.gazerah.jobpipe.activity.ActivityType;
import dev.gazerah.jobpipe.application.JobApplication;
import dev.gazerah.jobpipe.application.JobApplicationRepository;
import dev.gazerah.jobpipe.ws.NotificationService;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReminderServiceTest {

    @Mock
    private JobApplicationRepository repository;
    @Mock
    private ActivityEventRepository activityRepository;
    @Mock
    private NotificationService notifications;

    private ReminderService service() {
        return new ReminderService(repository, activityRepository, notifications,
                new SimpleMeterRegistry(), 3);
    }

    private JobApplication application(long id) {
        JobApplication app = mock(JobApplication.class);
        org.mockito.Mockito.lenient().when(app.getId()).thenReturn(id);
        org.mockito.Mockito.lenient().when(app.getUserId()).thenReturn(1L);
        org.mockito.Mockito.lenient().when(app.getCompany()).thenReturn("Acme");
        org.mockito.Mockito.lenient().when(app.getRole()).thenReturn("Engineer");
        return app;
    }

    @Test
    void skipsApplicationsAlreadyRemindedWithinTheWindow() {
        JobApplication fresh = application(1L);
        JobApplication reminded = application(2L);

        when(repository.findNeverContacted(any(), anyCollection())).thenReturn(List.of(fresh, reminded));
        when(repository.findStale(any(), anyCollection())).thenReturn(List.of());
        when(activityRepository.findApplicationIdsWithActivitySince(eq(ActivityType.REMINDER), any(), anyCollection()))
                .thenReturn(Set.of(2L));

        service().sendReminders();

        verify(notifications, times(1)).sendReminder(any(), any());
        verify(activityRepository, times(1)).save(any());
    }

    @Test
    void sendsNothingWhenEveryStaleApplicationWasAlreadyReminded() {
        JobApplication reminded = application(1L);
        when(repository.findNeverContacted(any(), anyCollection())).thenReturn(List.of(reminded));
        when(repository.findStale(any(), anyCollection())).thenReturn(List.of());
        when(activityRepository.findApplicationIdsWithActivitySince(eq(ActivityType.REMINDER), any(), anyCollection()))
                .thenReturn(Set.of(1L));

        service().sendReminders();

        verify(notifications, never()).sendReminder(any(), any());
    }
}
