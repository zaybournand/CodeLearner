package com.learn2code.backend.common.config;
import org.springframework.messaging.*;
import org.springframework.messaging.simp.stomp.*;
import org.springframework.messaging.support.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.AccessDeniedException;
public class StompAuthorizationInterceptor implements ChannelInterceptor {
   @Override public Message<?> preSend(Message<?> message, MessageChannel channel) {
    StompHeaderAccessor headers=MessageHeaderAccessor.getAccessor(message,StompHeaderAccessor.class);
    if (headers == null || headers.getCommand() == null) return message;
    var command=headers.getCommand();
    if (command == StompCommand.DISCONNECT) return message;
    if (!(headers.getUser() instanceof Authentication auth) || !auth.isAuthenticated()
        || auth instanceof org.springframework.security.authentication.AnonymousAuthenticationToken)
     throw new AccessDeniedException("Authentication required");
    String destination=headers.getDestination();
    if (command == StompCommand.SEND && (destination == null || !destination.matches("/app/sendMessage/[a-z0-9-]+")))
     throw new AccessDeniedException("Invalid message destination");
    if (command == StompCommand.SUBSCRIBE && (destination == null || !destination.matches("/topic/messages\\.[a-z0-9-]+")))
     throw new AccessDeniedException("Invalid subscription");
    return message;
   }
}
