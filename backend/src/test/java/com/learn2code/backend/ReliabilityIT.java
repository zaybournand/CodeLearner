package com.learn2code.backend;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.core.*;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.*;
import com.learn2code.backend.reliability.*;
import com.learn2code.backend.chat.dto.ChatRequest;
import com.learn2code.backend.chat.service.ChatCommands;
import com.learn2code.backend.roadmap.dto.ProgressRequest;
import com.learn2code.backend.roadmap.model.RoadmapStep;
import com.learn2code.backend.roadmap.repository.RoadmapStepRepository;
import com.learn2code.backend.roadmap.service.ProgressCommands;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@Testcontainers
@org.springframework.test.annotation.DirtiesContext(classMode = org.springframework.test.annotation.DirtiesContext.ClassMode.AFTER_CLASS)
@SpringBootTest(properties = {"spring.jpa.hibernate.ddl-auto=create-drop", "app.delivery.enabled=false", "app.outbox.initial-delay-ms=3600000"})
class ReliabilityIT {
    @Container static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");
    @Container static GenericContainer<?> rabbit = new GenericContainer<>("rabbitmq:3-management")
            .withExposedPorts(5672,61613)
            .withCommand("sh", "-c", "rabbitmq-plugins enable --offline rabbitmq_stomp && rabbitmq-server");
    @DynamicPropertySource static void properties(DynamicPropertyRegistry properties) {
        properties.add("spring.datasource.url", postgres::getJdbcUrl);
        properties.add("spring.datasource.username", postgres::getUsername);
        properties.add("spring.datasource.password", postgres::getPassword);
        properties.add("app.broker.host", rabbit::getHost);
        properties.add("app.broker.amqp-port", () -> rabbit.getMappedPort(5672));
        properties.add("app.broker.port", () -> rabbit.getMappedPort(61613));
        properties.add("app.broker.username", () -> "guest");
        properties.add("app.broker.password", () -> "guest");
    }
    @Autowired JdbcTemplate jdbc;
    @Autowired IdempotentRequests requests;
    @Autowired ChatCommands chats;
    @Autowired ProgressCommands progress;
    @Autowired RoadmapStepRepository steps;
    @Autowired OutboxPublisher outbox;
    @Autowired ConfirmedPublisher publisher;
    @Autowired ChatDeliveryConsumer consumer;
    @Autowired RabbitTemplate template;
    @Autowired CachingConnectionFactory connection;
    @Autowired PlatformTransactionManager manager;
    @Autowired org.springframework.amqp.rabbit.listener.RabbitListenerEndpointRegistry listeners;
    private String key() { return UUID.randomUUID().toString(); }
    private int count(String table) { return jdbc.queryForObject("SELECT count(*) FROM " + table, Integer.class); }

    @BeforeEach void reset() {
        jdbc.execute("TRUNCATE request_results,outbox_events,consumed_events,chat_messages,user_progress,roadmap_steps CASCADE");
        var admin = new RabbitAdmin(connection);
        admin.purgeQueue(QueueConfig.QUEUE, false);
        admin.purgeQueue(QueueConfig.QUEUE + ".dead", false);
    }
    @Test void retryAfterLostResponseReturnsSameChatAndOneEvent() {
        String key = key(); var payload = new ChatRequest("Hello", "react");
        var first = chats.create(7,"alice",key,payload);
        var retry = chats.create(7,"alice",key,payload);
        assertEquals(first.getId(),retry.getId());
        assertEquals(1,count("chat_messages")); assertEquals(1,count("outbox_events"));
    }
    @Test void sameKeyDifferentPayloadConflictsAndOtherUserIsIndependent() {
        String key = key(); chats.create(7,"alice",key,new ChatRequest("One","react"));
        assertThrows(RequestConflictException.class, () -> chats.create(7,"alice",key,new ChatRequest("Two","react")));
        chats.create(8,"bob",key,new ChatRequest("Two","react"));
        assertEquals(2,count("chat_messages"));
    }
    @Test void failureRollsBackBusinessChangeKeyAndOutbox() {
        assertThrows(IllegalStateException.class, () -> requests.execute(7,key(),"failure","payload",String.class, () -> {
            chats.create(7,"alice",key(),new ChatRequest("Never committed","react"));
            throw new IllegalStateException("Simulated crash before commit");
        }));
        assertEquals(0,count("chat_messages")); assertEquals(0,count("outbox_events")); assertEquals(0,count("request_results"));
    }
    @Test void concurrentRetriesProduceOnlyOneEffect() throws Exception {
        String key = key(); var start = new CountDownLatch(1);
        var pool = Executors.newFixedThreadPool(6);
        try {
            var futures = new ArrayList<Future<Long>>();
            for (int i=0;i<6;i++) futures.add(pool.submit(() -> { start.await(); return chats.create(7,"alice",key,new ChatRequest("Concurrent","react")).getId(); }));
            start.countDown(); var ids = new HashSet<Long>();
            for(var future:futures) ids.add(future.get(20,TimeUnit.SECONDS));
            assertEquals(1,ids.size()); assertEquals(1,count("outbox_events"));
        } finally { pool.shutdownNow(); }
    }
    @Test void replayingOldProgressDoesNotUndoNewerChange() {
        var step = steps.save(new RoadmapStep("react","Basics","",1));
        String first = key();
        progress.set(7,step.getId(),first,new ProgressRequest(true));
        progress.set(7,step.getId(),key(),new ProgressRequest(false));
        assertTrue(progress.set(7,step.getId(),first,new ProgressRequest(true)).completed());
        assertFalse(jdbc.queryForObject("SELECT is_completed FROM user_progress WHERE user_id=7",Boolean.class));
    }
    @Test void brokerFailureLeavesPendingEventAndWorkerCanResume() {
        chats.create(7,"alice",key(),new ChatRequest("Queued","react"));
        var failing = mock(ConfirmedPublisher.class);
        doThrow(new IllegalStateException("offline")).when(failing).send(anyString(),anyString(),anyString(),anyString(),anyString(),anyBoolean());
        new OutboxPublisher(jdbc,failing,manager).publishPending();
        assertNull(jdbc.queryForObject("SELECT published_at FROM outbox_events",Object.class));
        jdbc.update("UPDATE outbox_events SET next_attempt_at=CURRENT_TIMESTAMP");
        outbox.publishPending();
        assertNotNull(jdbc.queryForObject("SELECT published_at FROM outbox_events",Object.class));
        assertNotNull(template.receive(QueueConfig.QUEUE,5000));
    }
    @Test void unroutableMandatoryPublicationIsNotSuccess() {
        assertThrows(IllegalStateException.class, () -> publisher.send(QueueConfig.EXCHANGE,"no.binding",key(),"react","{}",true));
    }
    @Test void duplicateDeliveryIsIgnoredAfterCommit() {
        chats.create(7,"alice",key(),new ChatRequest("Delivery","react")); outbox.publishPending();
        var message = template.receive(QueueConfig.QUEUE,5000); assertNotNull(message);
        consumer.deliver(message); consumer.deliver(message);
        assertEquals(1,count("consumed_events"));
    }
    @Test void consumerFailureRollsBackDeduplicationMarker() {
        var failing = mock(ConfirmedPublisher.class);
        doThrow(new IllegalStateException("offline")).when(failing).send(anyString(),anyString(),anyString(),anyString(),anyString(),anyBoolean());
        var props = new MessageProperties(); props.setMessageId(key()); props.setHeader("topic","react");
        var message = new Message("{}".getBytes(),props);
        var tx = new TransactionTemplate(manager);
        assertThrows(IllegalStateException.class, () -> tx.executeWithoutResult(status -> new ChatDeliveryConsumer(jdbc,failing).deliver(message)));
        assertEquals(0,count("consumed_events"));
        consumer.deliver(message); assertEquals(1,count("consumed_events"));
    }

    @Test void durableQueueSurvivesBrokerRestart() throws Exception {
        chats.create(7,"alice",key(),new ChatRequest("Survives restart","react"));
        outbox.publishPending();
        assertEquals(0,rabbit.execInContainer("rabbitmqctl","stop_app").getExitCode());
        assertEquals(0,rabbit.execInContainer("rabbitmqctl","start_app").getExitCode());
        org.awaitility.Awaitility.await().atMost(java.time.Duration.ofSeconds(30)).ignoreExceptions()
                .untilAsserted(() -> assertNotNull(template.receive(QueueConfig.QUEUE,1000)));
    }
    @Test void listenerRetriesPoisonMessageThenDeadLettersIt() {
        publisher.send(QueueConfig.EXCHANGE,"chat.created",key(),"invalid topic","{}",true);
        listeners.start();
        try {
            org.awaitility.Awaitility.await().atMost(java.time.Duration.ofSeconds(45))
                    .untilAsserted(() -> assertNotNull(template.receive(QueueConfig.QUEUE + ".dead",500)));
            assertEquals(0,count("consumed_events"));
        } finally { listeners.stop(); }
    }
    @Test void listenerAcknowledgesAfterSuccessfulProcessing() {
        chats.create(7,"alice",key(),new ChatRequest("Acknowledged","react"));
        outbox.publishPending();
        listeners.start();
        try {
            org.awaitility.Awaitility.await().atMost(java.time.Duration.ofSeconds(20))
                    .untilAsserted(() -> assertEquals(1,count("consumed_events")));
        } finally { listeners.stop(); }
        assertNull(template.receive(QueueConfig.QUEUE,500));
    }
}
