package com.shopsense.api.config;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import static org.mockito.Mockito.*;

class CatalogStockSocketTest {
    @Test void onlyMatchingProductSubscriberReceivesPublicInventory() throws Exception {
        var socket = new CatalogStockSocket();
        var first = mock(WebSocketSession.class);
        var second = mock(WebSocketSession.class);
        when(first.getId()).thenReturn("one");
        when(second.getId()).thenReturn("two");
        when(first.isOpen()).thenReturn(true);
        when(second.isOpen()).thenReturn(true);
        UUID id = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        socket.afterConnectionEstablished(first);
        socket.afterConnectionEstablished(second);
        socket.handleTextMessage(first, new TextMessage("subscribe " + id));
        socket.handleTextMessage(second, new TextMessage("subscribe " + other));
        socket.stockChanged(new CatalogStockSocket.StockChanged(id, 3));
        verify(first).sendMessage(new TextMessage("stock " + id + " 3"));
        verify(second, never()).sendMessage(new TextMessage("stock " + id + " 3"));
    }
}
