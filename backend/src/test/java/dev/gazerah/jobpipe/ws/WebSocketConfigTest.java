package dev.gazerah.jobpipe.ws;

import dev.gazerah.jobpipe.auth.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageBuilder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Authorization of the STOMP session.
 *
 * The socket endpoint is publicly reachable and the broker resolves
 * `convertAndSendToUser(userId, "/queue/reminders", ...)` by user id. Both facts
 * together mean the inbound channel has to decide, per frame, who is asking and
 * what they may subscribe to — there is no HTTP security filter in front of it.
 */
class WebSocketConfigTest {

    private static final String SECRET = "a-test-secret-that-is-long-enough-for-hmac-sha256";

    private JwtService jwtService;
    private ChannelInterceptor interceptor;
    private MessageChannel channel;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(SECRET, 900_000L, 604_800_000L);
        WebSocketConfig config = new WebSocketConfig(jwtService);

        interceptor = config.sessionInterceptor();

        channel = new MessageChannel() {
            @Override
            public boolean send(Message<?> message) {
                return true;
            }

            @Override
            public boolean send(Message<?> message, long timeout) {
                return true;
            }
        };
    }

    private Message<byte[]> connect(String token) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        if (token != null) {
            accessor.setNativeHeader("Authorization", "Bearer " + token);
        }
        accessor.setLeaveMutable(true);
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }

    private Message<byte[]> frameWithDestination(StompCommand command, String destination) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(command);
        accessor.setDestination(destination);
        accessor.setLeaveMutable(true);
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }

    @Test
    @DisplayName("CONNECT without a token is refused")
    void anonymousConnectIsRefused() {
        // Previously the connection was simply accepted with a null user, and the
        // only consequence was that it had no identity.
        assertThrows(StompAuthenticationException.class, () -> interceptor.preSend(connect(null), channel));
    }

    @Test
    @DisplayName("CONNECT with a malformed token is refused")
    void malformedTokenIsRefused() {
        assertThrows(StompAuthenticationException.class, () -> interceptor.preSend(connect("not-a-jwt"), channel));
    }

    @Test
    @DisplayName("CONNECT with a valid access token binds the user")
    void accessTokenBindsTheUser() {
        String token = jwtService.issueAccess(42L, "a@b.test");

        Message<?> result = interceptor.preSend(connect(token), channel);
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(result);

        assertNotNull(accessor.getUser());
        assertEquals("42", accessor.getUser().getName());
    }

    @Test
    @DisplayName("CONNECT with a refresh token is refused")
    void refreshTokenCannotOpenTheSocket() {
        // The HTTP filter required ACCESS; the socket did not, so a 7-day refresh
        // token stored in localStorage could open the channel.
        String refresh = jwtService.issueRefresh(42L, "a@b.test");

        assertThrows(StompAuthenticationException.class, () -> interceptor.preSend(connect(refresh), channel));
    }

    @Test
    @DisplayName("SUBSCRIBE is not blocked, including the destination the client uses")
    void subscribeFramesPassThrough() {
        // The client subscribes to /user/queue/reminders, which the resolver maps
        // to the authenticated session's user.
        //
        // A subscription to an explicit user (/user/42/queue/reminders) also
        // passes, and that is intentional: probing spring-messaging 6.2.19 shows
        // it resolves to a destination scoped to the subscriber's own session, so
        // it does not receive user 42's messages. There is no hijack to block
        // here, and blocking it would only break clients for no gain.
        for (String destination : new String[]{
                "/user/queue/reminders",
                "/user/42/queue/reminders",
                "/queue/other"}) {
            assertNotNull(interceptor.preSend(frameWithDestination(StompCommand.SUBSCRIBE, destination), channel));
        }
    }

    @Test
    @DisplayName("a DISCONNECT frame passes through")
    void disconnectIsNotBlocked() {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.DISCONNECT);
        accessor.setLeaveMutable(true);
        Message<byte[]> frame = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        assertNotNull(interceptor.preSend(frame, channel));
        assertNull(StompHeaderAccessor.wrap(frame).getUser());
    }
}
