package com.shopsense.api.config;

import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;

/** Public, read-only product stock notifications. Never sends order or customer information. */
@Component
public class CatalogStockSocket extends TextWebSocketHandler {
    public record StockChanged(UUID productId, int stock) {}
    private record Subscription(WebSocketSession connection, UUID productId) {}
    private final ConcurrentHashMap<String, Subscription> connections = new ConcurrentHashMap<>();

    @Override public synchronized void afterConnectionEstablished(WebSocketSession session) throws IOException {
        if (connections.size() >= 256) { session.close(CloseStatus.SERVICE_OVERLOAD); return; }
        session.setTextMessageSizeLimit(64);
        connections.put(session.getId(), new Subscription(new ConcurrentWebSocketSessionDecorator(session, 1000, 512), null));
    }

    @Override protected void handleTextMessage(WebSocketSession session, TextMessage message) throws IOException {
        String value = message.getPayload();
        if (!value.startsWith("subscribe ")) { session.close(CloseStatus.POLICY_VIOLATION); return; }
        try {
            UUID id = UUID.fromString(value.substring(10));
            connections.computeIfPresent(session.getId(), (key, previous) -> new Subscription(previous.connection(), id));
            Subscription active = connections.get(session.getId());
            if (active != null) active.connection().sendMessage(new TextMessage("subscribed " + id));
        } catch (IllegalArgumentException invalid) { session.close(CloseStatus.BAD_DATA); }
    }

    @Override public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        connections.remove(session.getId());
    }

    @TransactionalEventListener
    public void stockChanged(StockChanged event) {
        for (var entry : connections.entrySet()) {
            var subscription = entry.getValue();
            if (!event.productId().equals(subscription.productId())) continue;
            try {
                subscription.connection().sendMessage(new TextMessage("stock " + event.productId() + " " + event.stock()));
            } catch (IOException | RuntimeException failure) {
                connections.remove(entry.getKey(), subscription);
                try { subscription.connection().close(); } catch (IOException | RuntimeException ignored) { }
            }
        }
    }
}
