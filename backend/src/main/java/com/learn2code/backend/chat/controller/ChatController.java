package com.learn2code.backend.chat.controller;
import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.messaging.handler.annotation.*;
import com.learn2code.backend.chat.dto.ChatRequest;
import com.learn2code.backend.chat.model.Chat;
import com.learn2code.backend.chat.service.ChatService;
import com.learn2code.backend.auth.service.CurrentUser;
@RestController @RequestMapping("/api/v1/chat")
public class ChatController {
 private final ChatService chats; private final CurrentUser current;
 public ChatController(ChatService chats, CurrentUser current) { this.chats=chats; this.current=current; }
 @GetMapping("/{topic}") public List<Chat> get(@PathVariable String topic) { return chats.getMessagesByTopic(topic); }
 private Chat save(String topic, ChatRequest request, Principal principal) {
  var user=current.require(principal);
  if (topic == null || !topic.matches("[a-z0-9-]+")) throw new IllegalArgumentException("Invalid topic");
  Chat message=new Chat(); message.setMessage(request.message()); message.setSender(user.getUsername());
  message.setTopic(topic); message.setTimestamp(LocalDateTime.now()); return chats.saveMessage(message);
 }
 @PostMapping public Chat create(@Valid @RequestBody ChatRequest request, Principal principal) { return save(request.topic(),request,principal); }
 @MessageMapping("/sendMessage/{topic}") @SendTo("/topic/messages.{topic}")
 public Chat send(@DestinationVariable String topic, @Valid @Payload ChatRequest request, Principal principal) { return save(topic,request,principal); }
}
