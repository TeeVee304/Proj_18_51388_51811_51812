package STCSM.toolmanager.security;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

/**
 * Interceptor for authenticating WebSocket connections using JWT tokens.
 */
@Component
public class WebSocketAuthInterceptor implements ChannelInterceptor {

    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;
    private final TokenRevocationService tokenRevocationService;

    /**
     * Constructs the WebSocketAuthInterceptor.
     *
     * @param jwtService         the service for JWT validation
     * @param userDetailsService the service to load user details
     */
    public WebSocketAuthInterceptor(JwtService jwtService, CustomUserDetailsService userDetailsService, TokenRevocationService tokenRevocationService) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
        this.tokenRevocationService = tokenRevocationService;
    }

    /**
     * Intercepts messages before they are sent to the channel.
     * Validates JWT token on STOMP CONNECT events.
     *
     * @param message the message to send
     * @param channel the target channel
     * @return the intercepted message, or throws an exception if unauthorized
     */
    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null) return message;

        StompCommand command = accessor.getCommand();

        if (StompCommand.CONNECT.equals(command)) {
            String authHeader = accessor.getFirstNativeHeader("Authorization");
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                String token = authHeader.substring(7);
                try {
                    String username = jwtService.extractUsername(token);
                    if (!tokenRevocationService.isRevoked(jwtService.extractJti(token))) {
                        UserDetails userDetails = userDetailsService.loadUserByUsername(username);
                        if (jwtService.isTokenValid(token, userDetails.getUsername())) {
                            accessor.setUser(new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities()));
                            return message;
                        }
                    }
                } catch (Exception ignored) {

                }
            }

            Object sessionAuth = accessor.getSessionAttributes() != null ? accessor.getSessionAttributes().get("authentication") : null;
            if (sessionAuth instanceof Authentication authentication) {
                accessor.setUser(authentication);
                return message;
            }

            throw new MessageDeliveryException(message, "Unauthorized: valid JWT required to connect");
        }

        if (StompCommand.SUBSCRIBE.equals(command) || StompCommand.SEND.equals(command)) {
            if (accessor.getUser() == null) {
                throw new MessageDeliveryException(message, "Unauthorized");
            }
        }

        return message;
    }
}
