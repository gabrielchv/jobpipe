package dev.gazerah.jobpipe.application;

import dev.gazerah.jobpipe.auth.UserPrincipal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/stats")
public class DashboardController {

    private final JobApplicationRepository repository;
    private final int staleDays;

    public DashboardController(JobApplicationRepository repository,
                               @Value("${app.reminder.stale-days}") int staleDays) {
        this.repository = repository;
        this.staleDays = staleDays;
    }

    /**
     * Per-user dashboard counts, cached for 60s.
     *
     * The key is explicit. `@Cacheable("stats")` without one keys on the method
     * arguments, and the only argument is the `UserPrincipal` Spring Security
     * builds for each request. `UserPrincipal` has no `equals`/`hashCode`, so the
     * key compared by identity, no two requests ever produced the same key, and
     * the cache never returned a hit — while still storing one entry per request
     * for a minute.
     */
    @GetMapping
    @Cacheable(value = "stats", key = "#principal.userId")
    public DashboardStats stats(@AuthenticationPrincipal UserPrincipal principal) {
        List<JobApplication> applications = repository.findByUserIdOrderByAppliedAtDesc(principal.getUserId());

        Map<ApplicationStatus, Long> byStatus = new EnumMap<>(ApplicationStatus.class);
        for (ApplicationStatus status : ApplicationStatus.values()) {
            byStatus.put(status, 0L);
        }
        for (JobApplication application : applications) {
            byStatus.compute(application.getStatus(), (k, v) -> v == null ? 1 : v + 1);
        }

        Instant cutoff = Instant.now().minus(staleDays, ChronoUnit.DAYS);
        long needsFollowUp = applications.stream()
                .filter(a -> ApplicationStatus.ACTIVE.contains(a.getStatus()))
                .filter(a -> a.getLastContactAt() == null ? a.getAppliedAt().isBefore(cutoff)
                                                          : a.getLastContactAt().isBefore(cutoff))
                .count();

        return new DashboardStats(applications.size(), needsFollowUp, byStatus);
    }
}
