package com.learn2code.backend.reliability;

import java.nio.charset.StandardCharsets;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.DependsOn;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@DependsOn("reliabilitySchema")
public class ChatDeliveryConsumer {
    private final JdbcTemplate jdbc;
    private final ConfirmedPublisher publisher;
    public ChatDeliveryConsumer(JdbcTemplate jdbc, ConfirmedPublisher publisher) { this.jdbc = jdbc; this.publisher = publisher; }

    @RabbitListener(queues = QueueConfig.QUEUE)
    @Transactional
    public void deliver(Message message) {
        String id = message.getMessageProperties().getMessageId();
        String topic = message.getMessageProperties().getHeader("topic");
        if (id == null || topic == null || !topic.matches("[a-z0-9-]+")) throw new IllegalArgumentException("Invalid delivery event");
        int inserted = jdbc.update("INSERT INTO consumed_events(id) VALUES (?) ON CONFLICT (id) DO NOTHING", id);
        if (inserted == 0) return;
        // On failure this transaction rolls back the deduplication marker as well.
        publisher.send("amq.topic", "messages." + topic, id, topic,
                new String(message.getBody(), StandardCharsets.UTF_8), false);
        // A crash after publish but before commit may broadcast twice; clients deduplicate by chat ID.
    }
}
