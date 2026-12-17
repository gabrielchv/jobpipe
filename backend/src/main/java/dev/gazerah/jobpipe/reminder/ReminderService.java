package dev.gazerah.jobpipe.reminder;

import dev.gazerah.jobpipe.activity.ActivityEvent;
import dev.gazerah.jobpipe.activity.ActivityEventRepository;
import dev.gazerah.jobpipe.activity.ActivityType;
import dev.gazerah.jobpipe.application.ApplicationStatus;
import dev.gazerah.jobpipe.application.JobApplication;
import dev.gazerah.jobpipe.application.JobApplicationRepository;
import dev.gazerah.jobpipe.ws.NotificationService;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class ReminderService {

    private final JobApplicationRepository repository;
    private final ActivityEventRepository activityRepository;
    private final NotificationService notifications;
    private final int staleDays;
    private final Counter remindersCounter;

    public ReminderService(JobApplicationRepository repository,
                           ActivityEventRepository activityRepository,
                           NotificationService notifications,
                           MeterRegistry meterRegistry,
                           @Value("${app.reminder.stale-days}") int staleDays) {
        this.repository = repository;
        this.activityRepository = activityRepository;
        this.notifications = notifications;
        this.staleDays = staleDays;
        this.remindersCounter = Counter.builder("jobpipe.reminders.total")
                .description("Total follow-up reminders sent")
                .register(meterRegistry);
    }

    @Scheduled(cron = "${app.reminder.cron}")
    @Transactional
    public void sendReminders() {
        Instant cutoff = Instant.now().minus(staleDays, ChronoUnit.DAYS);
        List<ApplicationStatus> active = new ArrayList<>(ApplicationStatus.ACTIVE);

        List<JobApplication> stale = new ArrayList<>();
        stale.addAll(repository.findNeverContacted(cutoff, active));
        stale.addAll(repository.findStale(cutoff, active));

        // The job runs daily and an untouched application stays stale until the
        // user acts, so without this the same reminder is sent every day. Skip
        // anything already reminded within the window.
        Set<Long> reminded = stale.isEmpty()
                ? Set.of()
                : new HashSet<>(activityRepository.findApplicationIdsWithActivitySince(
                        ActivityType.REMINDER, cutoff,
                        stale.stream().map(JobApplication::getId).toList()));

        for (JobApplication application : stale) {
            if (reminded.contains(application.getId())) {
                continue;
            }
            notifications.sendReminder(application.getUserId(), new ReminderPayload(
                    application.getId(),
                    application.getCompany(),
                    application.getRole(),
                    "Follow up on your application to " + application.getCompany(),
                    Instant.now()));

            activityRepository.save(new ActivityEvent(
                    application.getId(), ActivityType.REMINDER,
                    "Follow-up reminder"));

            remindersCounter.increment();
        }
    }
}
