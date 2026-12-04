package com.sbibank.enterprise.service;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;
import com.sbibank.enterprise.exception.BankingException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.function.Supplier;

@Service
public class FinancialRequests {

    private record Receipt(String fingerprint, String response) {}

    private final JdbcTemplate jdbc;
    private final JsonMapper json;

    public FinancialRequests(JdbcTemplate jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    @Transactional
    public <T> T execute(String username, String operation, String key, Object request, Class<T> type, Supplier<T> action) {
        if (key == null || !key.matches("[A-Za-z0-9_-]{16,80}")) {
            throw new BankingException("INVALID_IDEMPOTENCY_KEY", "Provide an Idempotency-Key of 16 to 80 characters.");
        }
        try {
            byte[] input = json.writeValueAsBytes(request);
            String fingerprint = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(input));
            int created = jdbc.update("""
                    insert into financial_requests (username, operation, request_key, fingerprint)
                    values (?, ?, ?, ?) on conflict do nothing
                    """, username, operation, key, fingerprint);
            if (created == 0) {
                Receipt existing = jdbc.queryForObject("""
                        select fingerprint, response from financial_requests
                        where username = ? and operation = ? and request_key = ?
                        """, (row, index) -> new Receipt(row.getString(1), row.getString(2)), username, operation, key);
                if (existing == null || !fingerprint.equals(existing.fingerprint())) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "This key belongs to a different request.");
                }
                return json.readValue(existing.response(), type);
            }
            T result = action.get();
            jdbc.update("""
                    update financial_requests set response = ?
                    where username = ? and operation = ? and request_key = ?
                    """, json.writeValueAsString(result), username, operation, key);
            return result;
        } catch (JacksonException | NoSuchAlgorithmException ex) {
            throw new IllegalStateException("Financial request could not be recorded", ex);
        }
    }
}
