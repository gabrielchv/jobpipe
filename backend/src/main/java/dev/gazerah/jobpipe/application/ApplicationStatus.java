package dev.gazerah.jobpipe.application;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

public enum ApplicationStatus {
    APPLIED,
    SCREENING,
    INTERVIEW,
    OFFER,
    REJECTED,
    WITHDRAWN;

    public static final Set<ApplicationStatus> ACTIVE = Set.of(APPLIED, SCREENING, INTERVIEW, OFFER);

    private static final Map<ApplicationStatus, Set<ApplicationStatus>> TRANSITIONS =
            new EnumMap<>(ApplicationStatus.class);

    static {
        TRANSITIONS.put(APPLIED, Set.of(SCREENING, REJECTED, WITHDRAWN));
        TRANSITIONS.put(SCREENING, Set.of(INTERVIEW, REJECTED, WITHDRAWN));
        TRANSITIONS.put(INTERVIEW, Set.of(OFFER, REJECTED, WITHDRAWN));
        TRANSITIONS.put(OFFER, Set.of(REJECTED, WITHDRAWN));
        TRANSITIONS.put(REJECTED, Set.of());
        TRANSITIONS.put(WITHDRAWN, Set.of());
    }

    public boolean canTransitionTo(ApplicationStatus target) {
        return TRANSITIONS.get(this).contains(target);
    }

    public boolean isTerminal() {
        return TRANSITIONS.get(this).isEmpty();
    }
}
