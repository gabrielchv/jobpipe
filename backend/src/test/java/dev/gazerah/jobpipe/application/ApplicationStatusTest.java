package dev.gazerah.jobpipe.application;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApplicationStatusTest {

    @Test
    void appliedCanMoveToScreening() {
        assertTrue(ApplicationStatus.APPLIED.canTransitionTo(ApplicationStatus.SCREENING));
    }

    @Test
    void appliedCannotSkipToInterviewOrOffer() {
        assertFalse(ApplicationStatus.APPLIED.canTransitionTo(ApplicationStatus.INTERVIEW));
        assertFalse(ApplicationStatus.APPLIED.canTransitionTo(ApplicationStatus.OFFER));
    }

    @Test
    void interviewCanReachOffer() {
        assertTrue(ApplicationStatus.INTERVIEW.canTransitionTo(ApplicationStatus.OFFER));
    }

    @Test
    void offerCanBeRejectedOrWithdrawn() {
        assertTrue(ApplicationStatus.OFFER.canTransitionTo(ApplicationStatus.REJECTED));
        assertTrue(ApplicationStatus.OFFER.canTransitionTo(ApplicationStatus.WITHDRAWN));
    }

    @Test
    void terminalStatusesHaveNoTransitions() {
        assertTrue(ApplicationStatus.REJECTED.isTerminal());
        assertTrue(ApplicationStatus.WITHDRAWN.isTerminal());
        assertFalse(ApplicationStatus.REJECTED.canTransitionTo(ApplicationStatus.APPLIED));
    }

    @Test
    void activeStatusesExcludeTerminal() {
        assertTrue(ApplicationStatus.ACTIVE.contains(ApplicationStatus.APPLIED));
        assertTrue(ApplicationStatus.ACTIVE.contains(ApplicationStatus.OFFER));
        assertFalse(ApplicationStatus.ACTIVE.contains(ApplicationStatus.REJECTED));
    }
}
