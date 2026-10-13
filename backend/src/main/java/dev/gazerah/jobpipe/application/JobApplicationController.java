package dev.gazerah.jobpipe.application;

import dev.gazerah.jobpipe.activity.dto.ActivityResponse;
import dev.gazerah.jobpipe.application.dto.AddNoteRequest;
import dev.gazerah.jobpipe.application.dto.ApplicationCreateRequest;
import dev.gazerah.jobpipe.application.dto.ApplicationResponse;
import dev.gazerah.jobpipe.application.dto.UpdateStatusRequest;
import dev.gazerah.jobpipe.auth.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/applications")
public class JobApplicationController {

    private final JobApplicationService service;

    public JobApplicationController(JobApplicationService service) {
        this.service = service;
    }

    @GetMapping
    public List<ApplicationResponse> list(@AuthenticationPrincipal UserPrincipal principal) {
        return service.list(principal.getUserId());
    }

    @GetMapping("/{id}")
    public ApplicationResponse get(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return service.get(principal.getUserId(), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicationResponse create(@AuthenticationPrincipal UserPrincipal principal,
                                      @Valid @RequestBody ApplicationCreateRequest request) {
        return service.create(principal.getUserId(), request);
    }

    @PatchMapping("/{id}/status")
    public ApplicationResponse updateStatus(@AuthenticationPrincipal UserPrincipal principal,
                                            @PathVariable Long id,
                                            @Valid @RequestBody UpdateStatusRequest request) {
        return service.updateStatus(principal.getUserId(), id, request.status());
    }

    @PostMapping("/{id}/contact")
    public ApplicationResponse touchContact(@AuthenticationPrincipal UserPrincipal principal,
                                            @PathVariable Long id) {
        return service.touchContact(principal.getUserId(), id);
    }

    @GetMapping("/{id}/timeline")
    public List<ActivityResponse> timeline(@AuthenticationPrincipal UserPrincipal principal,
                                           @PathVariable Long id) {
        return service.timeline(principal.getUserId(), id);
    }

    @PostMapping("/{id}/notes")
    @ResponseStatus(HttpStatus.CREATED)
    public ActivityResponse addNote(@AuthenticationPrincipal UserPrincipal principal,
                                    @PathVariable Long id,
                                    @Valid @RequestBody AddNoteRequest request) {
        return service.addNote(principal.getUserId(), id, request.message());
    }
}
