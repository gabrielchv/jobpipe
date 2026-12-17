package dev.gazerah.jobpipe.auth;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

@Component
public class JwtService {

    private final SecretKey key;
    private final Duration accessExpiration;
    private final Duration refreshExpiration;

    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.access-expiration-ms}") long accessExpirationMs,
                      @Value("${app.jwt.refresh-expiration-ms}") long refreshExpirationMs) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessExpiration = Duration.ofMillis(accessExpirationMs);
        this.refreshExpiration = Duration.ofMillis(refreshExpirationMs);
    }

    public String issueAccess(Long userId, String email) {
        return issueAccess(userId, email, 0);
    }

    public String issueRefresh(Long userId, String email) {
        return issueRefresh(userId, email, 0);
    }

    /**
     * Issues a token naming the user's current revocation counter.
     *
     * `tv` is checked against the row on every refresh and on every request, so
     * incrementing it withdraws every token issued before. Tokens minted without
     * the claim read as version 0, which is also the column default, so existing
     * sessions keep working until the first logout.
     */
    public String issueAccess(Long userId, String email, int tokenVersion) {
        return issue(userId, email, TokenType.ACCESS, accessExpiration, tokenVersion);
    }

    public String issueRefresh(Long userId, String email, int tokenVersion) {
        return issue(userId, email, TokenType.REFRESH, refreshExpiration, tokenVersion);
    }

    private String issue(Long userId, String email, TokenType type, Duration ttl, int tokenVersion) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(email)
                .claim("userId", userId)
                .claim("type", type.name())
                .claim("tv", tokenVersion)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(ttl)))
                .signWith(key)
                .compact();
    }

    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
