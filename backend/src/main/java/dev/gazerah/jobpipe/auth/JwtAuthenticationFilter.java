package dev.gazerah.jobpipe.auth;

import dev.gazerah.jobpipe.user.User;
import dev.gazerah.jobpipe.user.UserRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository userRepository;

    public JwtAuthenticationFilter(JwtService jwtService, UserRepository userRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");

        if (header != null && header.startsWith("Bearer ")) {
            authenticate(header.substring(7), request);
        }

        chain.doFilter(request, response);
    }

    private void authenticate(String token, HttpServletRequest request) {
        try {
            Claims claims = jwtService.parse(token);
            if (!TokenType.ACCESS.name().equals(claims.get("type", String.class))) {
                return;
            }
            Long userId = ((Number) claims.get("userId")).longValue();

            // A token issued before the user's last logout names an older token
            // version. Refusing it here is what makes `POST /api/auth/logout`
            // actually end the session instead of only asking the client to
            // forget the token.
            User user = userRepository.findById(userId).orElse(null);
            if (user == null) {
                SecurityContextHolder.clearContext();
                return;
            }
            Integer tokenVersion = claims.get("tv", Integer.class);
            if (tokenVersion != null && tokenVersion != user.getTokenVersion()) {
                SecurityContextHolder.clearContext();
                return;
            }

            UserPrincipal principal = new UserPrincipal(userId, claims.getSubject());

            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                    principal, null, principal.getAuthorities());
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

            SecurityContextHolder.getContext().setAuthentication(authentication);
        } catch (JwtException | IllegalArgumentException | NullPointerException e) {
            SecurityContextHolder.clearContext();
        }
    }
}
