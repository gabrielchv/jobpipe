package dev.gazerah.jobpipe.auth;

import dev.gazerah.jobpipe.auth.dto.AuthResponse;
import dev.gazerah.jobpipe.auth.dto.LoginRequest;
import dev.gazerah.jobpipe.auth.dto.RefreshRequest;
import dev.gazerah.jobpipe.auth.dto.SignupRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse signup(@Valid @RequestBody SignupRequest request) {
        return authService.signup(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/refresh")
    public AuthResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return authService.refresh(request);
    }

    /**
     * Revokes every token for the caller. The endpoint is behind `authenticated`
     * in SecurityConfig, so a stolen access token can also be revoked by the
     * owner signing out.
     */
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@AuthenticationPrincipal UserPrincipal principal) {
        // /api/auth/** is permitAll, so the filter chain can reach here without a
        // principal. Refuse rather than NPE on a null user.
        if (principal == null) {
            throw new org.springframework.security.authentication.BadCredentialsException("Authentication required");
        }
        authService.logout(principal.getUserId());
    }
}
