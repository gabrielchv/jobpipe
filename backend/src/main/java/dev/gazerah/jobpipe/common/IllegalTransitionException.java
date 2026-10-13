package dev.gazerah.jobpipe.common;

import dev.gazerah.jobpipe.application.ApplicationStatus;

public class IllegalTransitionException extends RuntimeException {

    public IllegalTransitionException(ApplicationStatus from, ApplicationStatus to) {
        super("Illegal status transition: " + from + " -> " + to);
    }
}
