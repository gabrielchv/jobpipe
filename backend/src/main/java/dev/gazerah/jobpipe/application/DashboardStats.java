package dev.gazerah.jobpipe.application;

import java.util.Map;

public record DashboardStats(
        long total,
        long needsFollowUp,
        Map<ApplicationStatus, Long> byStatus
) {
}
