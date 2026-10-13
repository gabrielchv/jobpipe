package dev.gazerah.jobpipe.application.dto;

import dev.gazerah.jobpipe.application.ApplicationStatus;
import dev.gazerah.jobpipe.application.JobApplication;

import java.time.Instant;

public record ApplicationResponse(
        Long id,
        String company,
        String role,
        String url,
        String location,
        String salary,
        String notes,
        ApplicationStatus status,
        Instant appliedAt,
        Instant lastContactAt
) {
    public static ApplicationResponse from(JobApplication a) {
        return new ApplicationResponse(
                a.getId(),
                a.getCompany(),
                a.getRole(),
                a.getUrl(),
                a.getLocation(),
                a.getSalary(),
                a.getNotes(),
                a.getStatus(),
                a.getAppliedAt(),
                a.getLastContactAt());
    }
}
