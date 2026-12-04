package com.sbibank.enterprise.service;

import com.sbibank.enterprise.config.JwtTokenProvider;
import com.sbibank.enterprise.model.AuthSession;
import com.sbibank.enterprise.repository.AuthSessionRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
public class AuthSessionService {

    public record Tokens(String accessToken, String refreshToken) {}

    private final AuthSessionRepository sessions;
    private final JwtTokenProvider tokens;

    public AuthSessionService(AuthSessionRepository sessions, JwtTokenProvider tokens) {
        this.sessions = sessions;
        this.tokens = tokens;
    }

    @Transactional
    public Tokens open(String username) {
        UUID id = UUID.randomUUID();
        Instant expires = Instant.now().plus(7, ChronoUnit.DAYS);
        String refresh = tokens.issue(username, id, "REFRESH", expires);
        AuthSession session = new AuthSession(id, username, refreshId(tokens.parse(refresh, "REFRESH")), expires);
        sessions.save(session);
        return issueAccess(session, refresh);
    }

    @Transactional(noRollbackFor = BadCredentialsException.class)
    public Tokens rotate(String refresh) {
        Claims claims;
        try {
            claims = tokens.parse(refresh, "REFRESH");
        } catch (JwtException | IllegalArgumentException ex) {
            throw new BadCredentialsException("Invalid session");
        }
        AuthSession session = sessions.findForUpdate(tokens.sessionId(claims))
                .filter(AuthSession::isActive)
                .filter(candidate -> candidate.getUsername().equals(claims.getSubject()))
                .orElseThrow(() -> new BadCredentialsException("Invalid session"));
        if (!session.getRefreshId().equals(refreshId(claims))) {
            session.revoke();
            throw new BadCredentialsException("Invalid session");
        }
        String next = tokens.issue(session.getUsername(), session.getId(), "REFRESH", session.getExpiresAt());
        session.rotate(refreshId(tokens.parse(next, "REFRESH")));
        return issueAccess(session, next);
    }

    @Transactional(readOnly = true)
    public String authenticate(String access) {
        Claims claims = tokens.parse(access, "ACCESS");
        return sessions.findById(tokens.sessionId(claims))
                .filter(AuthSession::isActive)
                .filter(session -> session.getUsername().equals(claims.getSubject()))
                .map(AuthSession::getUsername)
                .orElseThrow(() -> new BadCredentialsException("Invalid session"));
    }

    @Transactional
    public void close(String access) {
        Claims claims = tokens.parse(access, "ACCESS");
        sessions.findForUpdate(tokens.sessionId(claims)).ifPresent(AuthSession::revoke);
    }

    @Transactional
    public void closeAll(String username) {
        sessions.revokeAll(username);
    }

    private Tokens issueAccess(AuthSession session, String refresh) {
        Instant expires = Instant.now().plus(15, ChronoUnit.MINUTES);
        if (session.getExpiresAt().isBefore(expires)) {
            expires = session.getExpiresAt();
        }
        return new Tokens(tokens.issue(session.getUsername(), session.getId(), "ACCESS", expires), refresh);
    }

    private UUID refreshId(Claims claims) {
        return UUID.fromString(claims.getId());
    }
}
