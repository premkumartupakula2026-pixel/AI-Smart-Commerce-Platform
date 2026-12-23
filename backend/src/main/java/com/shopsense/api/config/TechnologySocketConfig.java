package com.shopsense.api.config;

import java.io.IOException;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.web.socket.handler.TextWebSocketHandler;

/** Public, read-only diagnostic socket; no cart, credentials or arbitrary broadcasts. */
@Configuration
@EnableWebSocket
public class TechnologySocketConfig implements WebSocketConfigurer {
    private final String[] origins;
    private final CatalogStockSocket catalogSocket;
    public TechnologySocketConfig(@Value("${shopsense.cors.allowed-origin}") String origins, CatalogStockSocket catalogSocket) {
        this.catalogSocket = catalogSocket;
        this.origins = java.util.Arrays.stream(origins.split(",")).map(String::trim).toArray(String[]::new);
    }
    @Override public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(new TextWebSocketHandler() {
            @Override public void afterConnectionEstablished(WebSocketSession session) throws IOException {
                session.setTextMessageSizeLimit(64);
                session.sendMessage(new TextMessage("ready"));
            }
            @Override protected void handleTextMessage(WebSocketSession session, TextMessage message) throws IOException {
                if (!"ping".equals(message.getPayload())) {
                    session.close(CloseStatus.POLICY_VIOLATION);
                    return;
                }
                session.sendMessage(new TextMessage("pong " + Instant.now()));
            }
        }, "/ws/technology").setAllowedOrigins(origins);
        registry.addHandler(catalogSocket, "/ws/catalog").setAllowedOrigins(origins);
    }
}
