package com.khanhpham.financetracker.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Slf4j
@Component
public class JwtUtils {

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    @Value("${app.jwt.expiration-ms}")
    private int jwtExpirationMs;

    private volatile String cachedSecret;
    private volatile SecretKey cachedSigningKey;
    private volatile JwtParser cachedJwtParser;

    @PostConstruct
    void init() {
        if (this.jwtSecret != null && !this.jwtSecret.isEmpty()) {
            ensureInitialized();
        }
    }

    private void ensureInitialized() {
        String currentSecret = this.jwtSecret;
        if (cachedJwtParser != null && currentSecret != null && currentSecret.equals(cachedSecret)) {
            return;
        }
        synchronized (this) {
            if (cachedJwtParser == null || (jwtSecret != null && !jwtSecret.equals(cachedSecret))) {
                byte[] keyBytes = jwtSecret.getBytes(StandardCharsets.UTF_8);
                SecretKey key = Keys.hmacShaKeyFor(keyBytes);
                this.cachedSigningKey = key;
                this.cachedJwtParser = Jwts.parser().verifyWith(key).build();
                this.cachedSecret = jwtSecret;
            }
        }
    }

    private SecretKey getSigningKey() {
        ensureInitialized();
        return cachedSigningKey;
    }

    private JwtParser getJwtParser() {
        ensureInitialized();
        return cachedJwtParser;
    }

    public String generateJwtToken(Authentication authentication) {
        UserDetailsImpl userPrincipal = (UserDetailsImpl) authentication.getPrincipal();

        return Jwts.builder()
                .subject(userPrincipal.getUsername())
                .issuedAt(new Date())
                .expiration(new Date((new Date()).getTime() + jwtExpirationMs))
                .signWith(getSigningKey())
                .compact();
    }

    public String generateJwtTokenFromUsername(String username) {
        return Jwts.builder()
                .subject(username)
                .issuedAt(new Date())
                .expiration(new Date((new Date()).getTime() + jwtExpirationMs))
                .signWith(getSigningKey())
                .compact();
    }

    public String getUsernameFromJwtToken(String token) {
        return getJwtParser()
                .parseSignedClaims(token)
                .getPayload()
                .getSubject();
    }

    public boolean validateJwtToken(String authToken) {
        try {
            getJwtParser().parseSignedClaims(authToken);
            return true;
        } catch (MalformedJwtException e) {
            log.error("Invalid JWT token: {}", e.getMessage());
        } catch (ExpiredJwtException e) {
            log.error("JWT token is expired: {}", e.getMessage());
        } catch (UnsupportedJwtException e) {
            log.error("JWT token is unsupported: {}", e.getMessage());
        } catch (IllegalArgumentException e) {
            log.error("JWT claims string is empty: {}", e.getMessage());
        }
        return false;
    }
}
