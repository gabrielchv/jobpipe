package dev.gazerah.jobpipe.application;

import dev.gazerah.jobpipe.activity.ActivityEvent;
import dev.gazerah.jobpipe.activity.ActivityEventRepository;
import dev.gazerah.jobpipe.activity.ActivityType;
import dev.gazerah.jobpipe.activity.dto.ActivityResponse;
import dev.gazerah.jobpipe.application.dto.ApplicationCreateRequest;
import dev.gazerah.jobpipe.application.dto.ApplicationResponse;
import dev.gazerah.jobpipe.common.NotFoundException;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class JobApplicationService {

    private final JobApplicationRepository repository;
    private final ActivityEventRepository activityRepository;

    public JobApplicationService(JobApplicationRepository repository,
                                 ActivityEventRepository activityRepository) {
        this.repository = repository;
        this.activityRepository = activityRepository;
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> list(Long userId) {
        return repository.findByUserIdOrderByAppliedAtDesc(userId).stream()
                .map(ApplicationResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ApplicationResponse get(Long userId, Long id) {
        return ApplicationResponse.from(require(userId, id));
    }

    @Transactional
    @CacheEvict(value = "stats", allEntries = true)
    public ApplicationResponse create(Long userId, ApplicationCreateRequest request) {
        JobApplication application = repository.save(new JobApplication(
                userId,
                request.company(),
                request.role(),
                request.url(),
                request.location(),
                request.salary(),
                request.notes(),
                request.appliedAt()));

        activityRepository.save(new ActivityEvent(
                application.getId(), ActivityType.CREATED, "Applied to " + request.company()));

        return ApplicationResponse.from(application);
    }

    @Transactional
    @CacheEvict(value = "stats", allEntries = true)
    public ApplicationResponse updateStatus(Long userId, Long id, ApplicationStatus status) {
        JobApplication application = require(userId, id);
        ApplicationStatus previous = application.getStatus();

        if (!application.changeStatus(status)) {
            // Already in that status: a no-op, not a transition to record.
            return ApplicationResponse.from(application);
        }

        activityRepository.save(new ActivityEvent(
                application.getId(), ActivityType.STATUS_CHANGED,
                previous + " -> " + status));

        return ApplicationResponse.from(application);
    }

    @Transactional
    @CacheEvict(value = "stats", allEntries = true)
    public ApplicationResponse touchContact(Long userId, Long id) {
        JobApplication application = require(userId, id);
        application.touchContact(Instant.now());

        activityRepository.save(new ActivityEvent(
                application.getId(), ActivityType.NOTE, "Followed up"));

        return ApplicationResponse.from(application);
    }

    @Transactional
    @CacheEvict(value = "stats", allEntries = true)
    public ActivityResponse addNote(Long userId, Long id, String message) {
        JobApplication application = require(userId, id);
        ActivityEvent event = activityRepository.save(
                new ActivityEvent(application.getId(), ActivityType.NOTE, message));
        return ActivityResponse.from(event);
    }

    @Transactional(readOnly = true)
    public List<ActivityResponse> timeline(Long userId, Long id) {
        require(userId, id);
        return activityRepository.findByApplicationIdOrderByCreatedAtDesc(id).stream()
                .map(ActivityResponse::from)
                .toList();
    }

    private JobApplication require(Long userId, Long id) {
        return repository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NotFoundException("Application not found"));
    }
}
