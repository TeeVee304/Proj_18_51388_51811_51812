package STCSM.toolmanager.security.config;

import STCSM.toolmanager.security.WebSocketAuthInterceptor;
import STCSM.toolmanager.security.WebSocketHandshakeAuthInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

import java.util.Arrays;

/**
 * Configuration class for the WebSocket message broker and STOMP endpoints.
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final WebSocketAuthInterceptor webSocketAuthInterceptor;
    private final WebSocketHandshakeAuthInterceptor webSocketHandshakeAuthInterceptor;
    private final String[] allowedOrigins;

    /**
     * Constructs the WebSocketConfig.
     *
     * @param webSocketAuthInterceptor the interceptor for WebSocket authentication
     */
    public WebSocketConfig(WebSocketAuthInterceptor webSocketAuthInterceptor, WebSocketHandshakeAuthInterceptor webSocketHandshakeAuthInterceptor, @Value("${stcsm.security.allowed-origins:http://localhost:5173,http://localhost:5174,http://127.0.0.1:5173}") String allowedOrigins) {
        this.webSocketAuthInterceptor = webSocketAuthInterceptor;
        this.webSocketHandshakeAuthInterceptor = webSocketHandshakeAuthInterceptor;
        this.allowedOrigins = Arrays.stream(allowedOrigins.split(",")).map(String::trim).toArray(String[]::new);
    }

    /**
     * Configures the message broker and application prefixes.
     *
     * @param config the MessageBrokerRegistry
     */
    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        config.enableSimpleBroker("/topic");
        config.setApplicationDestinationPrefixes("/app");
    }

    /**
     * Registers STOMP endpoints with their allowed origins.
     *
     * @param registry the StompEndpointRegistry
     */
    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws").setAllowedOrigins(allowedOrigins).addInterceptors(webSocketHandshakeAuthInterceptor).withSockJS();
    }

    /**
     * Configures interceptors for the inbound client channels.
     *
     * @param registration the ChannelRegistration
     */
    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(webSocketAuthInterceptor);
    }
}
