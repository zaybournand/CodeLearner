package com.learn2code.backend.chat.service;

import java.time.LocalDateTime;
import com.learn2code.backend.chat.dto.ChatRequest;
import com.learn2code.backend.chat.model.Chat;
import com.learn2code.backend.reliability.*;
import org.springframework.stereotype.Service;

@Service
public class ChatCommands {
    private final ChatService chats;
    private final IdempotentRequests requests;
    private final Outbox outbox;
    public ChatCommands(ChatService chats, IdempotentRequests requests, Outbox outbox) {
        this.chats = chats; this.requests = requests; this.outbox = outbox;
    }
    public Chat create(long userId, String sender, String requestId, ChatRequest request) {
        return requests.execute(userId, requestId, "chat.create", request, Chat.class, () -> {
            Chat message = new Chat();
            message.setMessage(request.message());
            message.setTopic(request.topic());
            message.setSender(sender);
            message.setTimestamp(LocalDateTime.now());
            Chat saved = chats.saveMessage(message);
            outbox.add(request.topic(), requests.encode(saved));
            return saved;
        });
    }
}
