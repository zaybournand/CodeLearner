package com.learn2code.backend;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.simp.stomp.*;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.access.AccessDeniedException;
import com.learn2code.backend.common.config.StompAuthorizationInterceptor;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
class StompAuthorizationTests {
 private final StompAuthorizationInterceptor interceptor=new StompAuthorizationInterceptor();
 private void send(StompCommand command,String destination,boolean authenticated) {
  var headers=StompHeaderAccessor.create(command); headers.setDestination(destination);
  if(authenticated) headers.setUser(new UsernamePasswordAuthenticationToken("owner",null,List.of(new SimpleGrantedAuthority("ROLE_USER"))));
  interceptor.preSend(MessageBuilder.createMessage(new byte[0],headers.getMessageHeaders()),null);
 }
 @Test void anonymousConnectIsDenied() { assertThrows(AccessDeniedException.class,()->send(StompCommand.CONNECT,"",false)); }
 @Test void anonymousSubscriptionIsDenied() { assertThrows(AccessDeniedException.class,()->send(StompCommand.SUBSCRIBE,"/topic/messages.react",false)); }
 @Test void cannotPublishDirectlyToBroker() { assertThrows(AccessDeniedException.class,()->send(StompCommand.SEND,"/topic/messages.react",true)); }
 @Test void cannotSubscribeToArbitraryQueues() { assertThrows(AccessDeniedException.class,()->send(StompCommand.SUBSCRIBE,"/queue/private",true)); }
 @Test void authenticatedChatDestinationsAreAllowed() {
  assertThrows(AccessDeniedException.class,()->send(StompCommand.SEND,"/app/sendMessage/react",true));
  assertDoesNotThrow(()->send(StompCommand.SUBSCRIBE,"/topic/messages.react",true));
 }
}
