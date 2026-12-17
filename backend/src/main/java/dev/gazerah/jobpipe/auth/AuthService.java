package dev.gazerah.jobpipe.auth;

import dev.gazerah.jobpipe.auth.dto.AuthResponse;
import dev.gazerah.jobpipe.auth.dto.LoginRequest;
import dev.gazerah.jobpipe.auth.dto.RefreshRequest;
import dev.gazerah.jobpipe.auth.dto.SignupRequest;
import dev.gazerah.jobpipe.common.ConflictException;
import dev.gazerah.jobpipe.user.User;
import dev.gazerah.jobpipe.user.UserRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse signup(SignupRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new ConflictException("Email already registered");
        }

        try {
            // `saveAndFlush` so the unique-email constraint is checked here, not
            // at commit — a concurrent signup for the same address would
            // otherwise surface as a 500 from the flush rather than a 409.
            User user = userRepository.saveAndFlush(new User(
                    request.email(),
                    passwordEncoder.encode(request.password()),
                    request.fullName()));
            return toResponse(user);
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("Email already registered");
        }
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid email or password");
        }

        return toResponse(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse refresh(RefreshRequest request) {
        Claims claims;
        try {
            claims = jwtService.parse(request.refreshToken());
        } catch (JwtException | IllegalArgumentException e) {
            throw new BadCredentialsException("Invalid refresh token");
        }

        if (!TokenType.REFRESH.name().equals(claims.get("type", String.class))) {
            throw new BadCredentialsException("Invalid refresh token");
        }

        User user = userRepository.findByEmail(claims.getSubject())
                .orElseThrow(() -> new BadCredentialsException("Invalid refresh token"));

        // A token from before the user's last logout (or a stolen one after it)
        // names an older revision; refuse it rather than mint a fresh pair.
        Integer tokenVersion = claims.get("tv", Integer.class);
        if (tokenVersion != null && tokenVersion != user.getTokenVersion()) {
            throw new BadCredentialsException("Invalid refresh token");
        }

        return toResponse(user);
    }

    /**
     * Withdraws every token issued for this user.
     *
     * A JWT cannot be un-signed, so revocation is a counter the token names and
     * the server moves past. Both the refresh path and the access-token filter
     * compare `tv` against the row.
     */
    @Transactional
    public void logout(Long userId) {
        userRepository.findById(userId).ifPresent(user -> {
            user.revokeTokens();
            userRepository.save(user);
        });
    }

    private AuthResponse toResponse(User user) {
        return new AuthResponse(
                jwtService.issueAccess(user.getId(), user.getEmail(), user.getTokenVersion()),
                jwtService.issueRefresh(user.getId(), user.getEmail(), user.getTokenVersion()),
                user.getId(),
                user.getFullName(),
                user.getEmail());
    }
}
