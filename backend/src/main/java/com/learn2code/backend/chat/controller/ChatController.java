package com.learn2code.backend.chat.controller;

import java.security.Principal;
import java.util.List;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import com.learn2code.backend.chat.dto.ChatRequest;
import com.learn2code.backend.chat.model.Chat;
import com.learn2code.backend.chat.service.*;
import com.learn2code.backend.auth.service.CurrentUser;

@RestController
@RequestMapping("/api/v1/chat")
public class ChatController {
    private final ChatService chats;
    private final ChatCommands commands;
    private final CurrentUser current;
    public ChatController(ChatService chats, ChatCommands commands, CurrentUser current) {
        this.chats = chats; this.commands = commands; this.current = current;
    }
    @GetMapping("/{topic}")
    public List<Chat> get(@PathVariable String topic) { return chats.getMessagesByTopic(topic); }

    @PostMapping
    public Chat create(@RequestHeader("Idempotency-Key") String key,
                       @Valid @RequestBody ChatRequest request, Principal principal) {
        var user = current.require(principal);
        return commands.create(user.getId(), user.getUsername(), key, request);
    }
}
