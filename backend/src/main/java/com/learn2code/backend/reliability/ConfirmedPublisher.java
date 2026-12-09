package com.learn2code.backend.reliability;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
public class ConfirmedPublisher {
    private final RabbitTemplate rabbit;
    public ConfirmedPublisher(RabbitTemplate rabbit) { this.rabbit = rabbit; }

    public void send(String exchange, String route, String id, String topic, String body, boolean requireRoute) {
        var properties = new MessageProperties();
        properties.setMessageId(id);
        properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        properties.setDeliveryMode(MessageDeliveryMode.PERSISTENT);
        properties.setHeader("topic", topic);
        properties.setHeader("requireRoute", requireRoute);
        var correlation = new CorrelationData(java.util.UUID.randomUUID().toString());
        rabbit.send(exchange, route, new Message(body.getBytes(StandardCharsets.UTF_8), properties), correlation);
        try {
            var confirm = correlation.getFuture().get(5, TimeUnit.SECONDS);
            if (!confirm.isAck() || correlation.getReturned() != null) throw new IllegalStateException("Broker rejected or could not route event");
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Publish interrupted", ex);
        } catch (Exception ex) { throw new IllegalStateException("Publish was not confirmed", ex); }
    }
}
