package dev.gazerah.jobpipe.ws;

import dev.gazerah.jobpipe.auth.JwtService;
import dev.gazerah.jobpipe.auth.TokenType;
import dev.gazerah.jobpipe.user.User;
import dev.gazerah.jobpipe.user.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final JwtService jwtService;
    private final UserRepository userRepository;

    @Autowired
    public WebSocketConfig(JwtService jwtService, UserRepository userRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    /** For tests that exercise the interceptor without a user table. */
    WebSocketConfig(JwtService jwtService) {
        this(jwtService, null);
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/queue");
        registry.setUserDestinationPrefix("/user");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws").setAllowedOriginPatterns("*");
    }

    /**
     * Authentication for the STOMP session.
     *
     * The socket endpoint is publicly reachable and has no HTTP security filter in
     * front of it, so this interceptor is the only place that decides who is
     * connected. Previously it authenticated only when a token happened to be
     * present and never rejected anything.
     *
     * Two changes:
     *
     * 1. CONNECT without a bearer token is refused. An anonymous socket could
     *    still use the broker: `enableSimpleBroker("/queue")` lets any connected
     *    client SUBSCRIBE to a broker destination and any connected client SEND
     *    to one, which is an unauthenticated message channel inside the
     *    application's own namespace. Nothing in the app publishes there today,
     *    so this was a latent hole rather than an active leak — and a null-user
     *    session can never receive its own reminders anyway, so no legitimate
     *    client loses anything.
     *
     * 2. Only an ACCESS token authenticates the session. `JwtService` issues both
     *    kinds and both are valid signed tokens with the same claims; the HTTP
     *    filter checks `type == ACCESS` but this interceptor did not, so a 7-day
     *    refresh token — which the frontend keeps in localStorage — could open
     *    the socket that a 15-minute access token was meant to guard.
     *
     * What is deliberately *not* changed, because it was investigated and found
     * not to be a defect: a client can subscribe to `/user/{otherId}/queue/...`
     * and Spring's `DefaultUserDestinationResolver` accepts the destination,
     * placing the explicit name in the target. It does not deliver another user's
     * messages. Probed directly against spring-messaging 6.2.19: a message sent
     * to user 42 resolves to `/queue/reminders-user<session>`, while an
     * attacker's subscription to `/user/42/queue/reminders` resolves to
     * `/42/queue/reminders-user<the attacker's own session>` — a different
     * destination, scoped to the attacker's own session. There is no
     * user-destination hijack to close here.
     */
    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(sessionInterceptor());
    }

    /**
     * The inbound-frame policy, exposed package-private so it can be tested
     * directly. `ChannelRegistration` does not let a caller read its interceptors
     * back, and reflection would be a worse seam than this.
     */
    ChannelInterceptor sessionInterceptor() {
        return new ChannelInterceptor() {
            @Override
            public Message<?> preSend(Message<?> message, MessageChannel channel) {
                StompHeaderAccessor accessor =
                        MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
                if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
                    authenticate(accessor);
                }
                return message;
            }
        };
    }

    /** Binds the user from a valid access token, or refuses the connection. */
    private void authenticate(StompHeaderAccessor accessor) {
        String header = accessor.getFirstNativeHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw new StompAuthenticationException("a bearer access token is required");
        }

        Claims claims;
        try {
            claims = jwtService.parse(header.substring(7));
        } catch (JwtException | IllegalArgumentException e) {
            throw new StompAuthenticationException("invalid token");
        }

        if (!TokenType.ACCESS.name().equals(claims.get("type", String.class))) {
            throw new StompAuthenticationException("an access token is required, not a refresh token");
        }

        Object userId = claims.get("userId");
        if (!(userId instanceof Number number)) {
            throw new StompAuthenticationException("token carries no user");
        }

        // The same revocation check the HTTP filter makes: a token issued before
        // the user logged out must not open a socket either.
        if (userRepository != null) {
            User user = userRepository.findById(number.longValue()).orElse(null);
            Integer tokenVersion = claims.get("tv", Integer.class);
            if (user == null || (tokenVersion != null && tokenVersion != user.getTokenVersion())) {
                throw new StompAuthenticationException("token has been revoked");
            }
        }

        accessor.setUser(new StompPrincipal(String.valueOf(number.longValue())));
    }
}
