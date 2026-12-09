package com.learn2code.backend.common.config;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.*;
import org.springframework.messaging.simp.config.*;
import org.springframework.messaging.simp.stomp.*;
import org.springframework.messaging.support.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.socket.config.annotation.*;
@Configuration @EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {
 @Value("${app.allowed-origins:http://localhost:3000,http://127.0.0.1:3000,https://learn2code.vercel.app}") private String origins;
 @Value("${app.broker.host:127.0.0.1}") private String host;
 @Value("${app.broker.port:61613}") private int port;
 @Value("${app.broker.username:guest}") private String username;
 @Value("${app.broker.password:guest}") private String password;
 @Value("${app.broker.virtual-host:/}") private String virtualHost;
 @Override public void registerStompEndpoints(StompEndpointRegistry registry) {
  registry.addEndpoint("/ws").setAllowedOrigins(origins.split(",")).withSockJS();
 }
 @Override public void configureMessageBroker(MessageBrokerRegistry registry) {
  registry.setApplicationDestinationPrefixes("/app");
  registry.enableStompBrokerRelay("/topic", "/queue").setRelayHost(host).setRelayPort(port).setVirtualHost(virtualHost)
   .setClientLogin(username).setClientPasscode(password).setSystemLogin(username).setSystemPasscode(password);
 }
 @Override public void configureClientInboundChannel(ChannelRegistration registration) {
  registration.interceptors(new StompAuthorizationInterceptor());
 }
}
