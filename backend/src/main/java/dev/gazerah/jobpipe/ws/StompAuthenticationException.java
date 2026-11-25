package dev.gazerah.jobpipe.ws;

/**
 * Raised when a STOMP frame is refused by {@link WebSocketConfig}.
 *
 * Thrown from a {@code ChannelInterceptor}; Spring closes the session and sends
 * an ERROR frame to the client.
 */
public class StompAuthenticationException extends RuntimeException {

    public StompAuthenticationException(String message) {
        super(message);
    }
}
