package com.learn2code.backend.reliability;

import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
public class Outbox {
    private final JdbcTemplate jdbc;
    public Outbox(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Transactional(propagation = Propagation.MANDATORY)
    public void add(String topic, String payload) {
        jdbc.update("INSERT INTO outbox_events(id,topic,payload) VALUES (?,?,?)", UUID.randomUUID().toString(), topic, payload);
    }
}
