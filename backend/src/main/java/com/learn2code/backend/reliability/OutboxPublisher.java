package com.learn2code.backend.reliability;

import org.springframework.context.annotation.DependsOn;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.slf4j.LoggerFactory;

@Component
@DependsOn("reliabilitySchema")
public class OutboxPublisher {
    private final JdbcTemplate jdbc;
    private final ConfirmedPublisher publisher;
    private final TransactionTemplate transaction;
    public OutboxPublisher(JdbcTemplate jdbc, ConfirmedPublisher publisher, PlatformTransactionManager manager) {
        this.jdbc = jdbc; this.publisher = publisher; this.transaction = new TransactionTemplate(manager);
    }

    @Scheduled(fixedDelayString = "${app.outbox.poll-ms:1000}", initialDelayString = "${app.outbox.initial-delay-ms:1000}")
    public void publishPending() {
        transaction.executeWithoutResult(status -> {
            var events = jdbc.queryForList("SELECT * FROM outbox_events WHERE published_at IS NULL AND next_attempt_at <= CURRENT_TIMESTAMP ORDER BY created_at LIMIT 10 FOR UPDATE SKIP LOCKED");
            for (var event : events) {
                String id = (String) event.get("id");
                try {
                    publisher.send(QueueConfig.EXCHANGE, "chat.created", id, (String) event.get("topic"), (String) event.get("payload"), true);
                    jdbc.update("UPDATE outbox_events SET published_at=CURRENT_TIMESTAMP WHERE id=?", id);
                } catch (RuntimeException ex) {
                    int attempts = ((Number) event.get("attempts")).intValue() + 1;
                    int delay = (int) Math.min(300, Math.pow(2, Math.min(attempts, 9)));
                    jdbc.update("UPDATE outbox_events SET attempts=?,next_attempt_at=CURRENT_TIMESTAMP + (? * INTERVAL '1 second') WHERE id=?", attempts, delay, id);
                    LoggerFactory.getLogger(getClass()).warn("Event {} remains pending after attempt {}", id, attempts);
                }
            }
        });
    }
}
