package com.learn2code.backend.reliability;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.config.*;
import org.springframework.amqp.rabbit.connection.*;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.retry.RejectAndDontRequeueRecoverer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;

@Configuration
public class QueueConfig {
    public static final String EXCHANGE = "codelearner.events";
    public static final String QUEUE = "codelearner.chat.delivery";

    @Bean
    public CachingConnectionFactory rabbitConnectionFactory(
            @Value("${app.broker.host:127.0.0.1}") String host,
            @Value("${app.broker.amqp-port:5672}") int port,
            @Value("${app.broker.username:guest}") String username,
            @Value("${app.broker.password:guest}") String password,
            @Value("${app.broker.virtual-host:/}") String virtualHost) {
        var factory = new CachingConnectionFactory(host, port);
        factory.setUsername(username);
        factory.setPassword(password);
        factory.setVirtualHost(virtualHost);
        factory.setConnectionTimeout(5000);
        factory.setPublisherConfirmType(CachingConnectionFactory.ConfirmType.CORRELATED);
        factory.setPublisherReturns(true);
        return factory;
    }

    @Bean
    public Declarables deliveryTopology() {
        var exchange = new DirectExchange(EXCHANGE, true, false);
        var deadExchange = new DirectExchange(EXCHANGE + ".dead", true, false);
        var queue = QueueBuilder.durable(QUEUE).quorum()
                .deadLetterExchange(deadExchange.getName()).deadLetterRoutingKey("failed")
                .withArgument("x-dead-letter-strategy", "at-least-once")
                .withArgument("x-overflow", "reject-publish").build();
        var deadQueue = QueueBuilder.durable(QUEUE + ".dead").quorum().build();
        return new Declarables(exchange, deadExchange, queue, deadQueue,
                BindingBuilder.bind(queue).to(exchange).with("chat.created"),
                BindingBuilder.bind(deadQueue).to(deadExchange).with("failed"));
    }

    @Bean
    public RabbitTemplate rabbitTemplate(CachingConnectionFactory factory) {
        var template = new RabbitTemplate(factory);
        // A live topic with no subscribers is intentionally allowed: history lives in PostgreSQL.
        template.setMandatoryExpressionString("messageProperties.headers['requireRoute'] == true");
        return template;
    }

    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(CachingConnectionFactory factory, @Value("${app.delivery.enabled:true}") boolean enabled) {
        var listener = new SimpleRabbitListenerContainerFactory();
        listener.setConnectionFactory(factory);
        listener.setAutoStartup(enabled);
        listener.setAcknowledgeMode(AcknowledgeMode.AUTO); // ack only after the transactional listener returns
        listener.setPrefetchCount(10);
        listener.setDefaultRequeueRejected(false);
        listener.setAdviceChain(RetryInterceptorBuilder.stateless().maxAttempts(5)
                .backOffOptions(1000, 2, 10000).recoverer(new RejectAndDontRequeueRecoverer()).build());
        return listener;
    }
}
