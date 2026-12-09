package com.learn2code.backend.reliability;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.context.annotation.DependsOn;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.PlatformTransactionManager;

@Service
@DependsOn("reliabilitySchema")
public class IdempotentRequests {
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    private final TransactionTemplate transaction;

    public IdempotentRequests(JdbcTemplate jdbc, ObjectMapper json, PlatformTransactionManager manager) {
        this.jdbc = jdbc;
        this.json = json;
        this.transaction = new TransactionTemplate(manager);
    }

    public <T> T execute(long userId, String key, String operation, Object payload, Class<T> type, Supplier<T> action) {
        String id = userId + ":" + UUID.fromString(key);
        String fingerprint = fingerprint(operation + "\n" + encode(payload));
        return transaction.execute(status -> {
            // PostgreSQL's unique constraint waits for concurrent transactions using the same key.
            jdbc.update("INSERT INTO request_results(id,fingerprint) VALUES (?,?) ON CONFLICT (id) DO NOTHING", id, fingerprint);
            var row = jdbc.queryForMap("SELECT fingerprint,response FROM request_results WHERE id=? FOR UPDATE", id);
            if (!fingerprint.equals(row.get("fingerprint"))) throw new RequestConflictException();
            if (row.get("response") != null) return decode((String) row.get("response"), type);
            T result = action.get();
            jdbc.update("UPDATE request_results SET response=? WHERE id=?", encode(result), id);
            return result;
        });
    }

    public String encode(Object value) {
        try { return json.writeValueAsString(value); }
        catch (Exception ex) { throw new IllegalStateException("Unable to encode result", ex); }
    }
    private <T> T decode(String value, Class<T> type) {
        try { return json.readValue(value, type); }
        catch (Exception ex) { throw new IllegalStateException("Unable to read saved result", ex); }
    }
    private String fingerprint(String value) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); }
        catch (Exception ex) { throw new IllegalStateException(ex); }
    }
}
