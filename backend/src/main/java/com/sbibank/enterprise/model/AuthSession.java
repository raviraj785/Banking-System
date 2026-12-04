package com.sbibank.enterprise.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "auth_sessions")
public class AuthSession {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String username;

    @Column(nullable = false)
    private UUID refreshId;

    @Column(nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private boolean revoked;

    protected AuthSession() {}

    public AuthSession(UUID id, String username, UUID refreshId, Instant expiresAt) {
        this.id = id;
        this.username = username;
        this.refreshId = refreshId;
        this.expiresAt = expiresAt;
    }

    public UUID getId() { return id; }
    public String getUsername() { return username; }
    public UUID getRefreshId() { return refreshId; }
    public Instant getExpiresAt() { return expiresAt; }
    public void rotate(UUID nextRefreshId) { refreshId = nextRefreshId; }
    public void revoke() { revoked = true; }
    public boolean isActive() { return !revoked && Instant.now().isBefore(expiresAt); }
}
