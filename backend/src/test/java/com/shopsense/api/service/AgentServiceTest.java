package com.shopsense.api.service;

import com.shopsense.api.dto.AiDtos.CompareResponse;
import com.shopsense.api.dto.CartDtos.AddItemRequest;
import com.shopsense.api.dto.ProductDtos.ProductResponse;
import com.shopsense.api.dto.WishlistDtos.AddWishlistItemRequest;
import com.shopsense.api.entity.ChatMessage;
import com.shopsense.api.entity.Conversation;
import com.shopsense.api.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AgentServiceTest {
    private static final String EMAIL = "customer@example.test";
    private final ConversationRepository conversations = mock(ConversationRepository.class);
    private final ChatMessageRepository messages = mock(ChatMessageRepository.class);
    private final AgentExecutionRepository executions = mock(AgentExecutionRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final AIProductSearchService ai = mock(AIProductSearchService.class);
    private final ProductService products = mock(ProductService.class);
    private final CartService cart = mock(CartService.class);
    private final WishlistService wishlist = mock(WishlistService.class);
    private final OrderService orders = mock(OrderService.class);
    private final GeminiService gemini = mock(GeminiService.class);
    private final AgentService service = new AgentService(conversations, messages, executions, users, ai, products, cart, wishlist, orders, gemini);
    private final UUID conversationId = UUID.randomUUID();
    private final Conversation conversation = new Conversation();
    private final UUID first = UUID.randomUUID();
    private final UUID second = UUID.randomUUID();
    private final UUID third = UUID.randomUUID();

    @BeforeEach
    void setup() {
        when(conversations.findByIdAndUserEmailIgnoreCase(conversationId, EMAIL)).thenReturn(Optional.of(conversation));
        when(gemini.planAgentAction(anyString())).thenReturn(Optional.empty());
        ChatMessage previous = new ChatMessage();
        previous.setRole("assistant");
        previous.setProductRefs(List.of(first, second, third).toString());
        when(messages.findTop20ByConversationOrderByCreatedAtDesc(conversation)).thenReturn(List.of(previous));
        when(products.findById(first)).thenReturn(product(first, "Laptop A"));
        when(products.findById(second)).thenReturn(product(second, "Laptop B"));
        when(products.findById(third)).thenReturn(product(third, "Laptop C"));
    }

    @Test
    void failedCartActionReportsFailure() {
        when(cart.add(eq(EMAIL), any(AddItemRequest.class))).thenThrow(new ResponseStatusException(HttpStatus.CONFLICT, "Out of stock"));
        var result = service.run(conversationId, "Add the first one to my cart", EMAIL);
        assertTrue(result.answer().contains("could not add"));
        assertEquals("error", result.toolExecutions().getFirst().status());
        verify(cart).add(EMAIL, new AddItemRequest(first, 1));
    }

    @Test
    void failedWishlistActionReportsFailure() {
        when(wishlist.add(eq(EMAIL), any(AddWishlistItemRequest.class))).thenThrow(new IllegalStateException("Unavailable"));
        var result = service.run(conversationId, "Add the second one to my wishlist", EMAIL);
        assertTrue(result.answer().contains("could not save"));
        assertEquals("error", result.toolExecutions().getFirst().status());
        verify(wishlist).add(EMAIL, new AddWishlistItemRequest(second));
    }

    @Test
    void failedCartSummaryDoesNotDereferenceNull() {
        when(cart.get(EMAIL)).thenThrow(new IllegalStateException("Unavailable"));
        var result = service.run(conversationId, "Show my cart", EMAIL);
        assertTrue(result.answer().contains("could not load"));
        assertEquals("error", result.toolExecutions().getFirst().status());
    }

    @Test
    void failedOrderStatusDoesNotDereferenceNull() {
        when(orders.getOrders(EMAIL)).thenThrow(new IllegalStateException("Unavailable"));
        var result = service.run(conversationId, "Track order", EMAIL);
        assertTrue(result.answer().contains("could not load"));
        assertEquals("error", result.toolExecutions().getFirst().status());
    }

    @Test
    void modelCannotAuthorizeCartMutationForNegatedRequest() {
        when(gemini.planAgentAction(anyString())).thenReturn(Optional.of(new GeminiService.AgentPlan("addToCart", Map.of("productId", first.toString()))));
        var result = service.run(conversationId, "Do not add the first one to my cart", EMAIL);
        assertTrue(result.answer().contains("not changed"));
        verify(cart, never()).add(anyString(), any(AddItemRequest.class));
    }

    @Test
    void compareFirstTwoUsesExactlyTwoProducts() {
        when(ai.compare(List.of(first, second))).thenReturn(new CompareResponse(first, second, "Compared two products", List.of()));
        var result = service.run(conversationId, "Compare the first two", EMAIL);
        assertEquals(2, result.products().size());
        verify(ai).compare(List.of(first, second));
    }

    @Test
    void missingEarlierProductDoesNotShiftOrdinalSelection() {
        when(products.findById(first)).thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Missing"));
        service.run(conversationId, "Add the first one to my cart", EMAIL);
        verify(cart, never()).add(anyString(), any(AddItemRequest.class));
    }

    @Test
    void deletedConversationCannotBeResumed() {
        conversation.setActive(false);
        var error = assertThrows(ResponseStatusException.class,
            () -> service.run(conversationId, "Show laptops", EMAIL));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verifyNoInteractions(cart, wishlist);
    }

    @Test
    void checksStockOfReferencedProduct() {
        var result = service.run(conversationId, "Check stock of the first one", EMAIL);
        assertTrue(result.answer().contains("7 units in stock"));
        assertEquals("checkStock", result.toolExecutions().getFirst().toolName());
    }

    private ProductResponse product(UUID id, String name) {
        return new ProductResponse(id, name, "laptop", "Demo", "Laptop", "Laptop",
            BigDecimal.valueOf(50000), null, UUID.randomUUID(), "Electronics", "Laptops",
            BigDecimal.valueOf(4), 12, "SKU", 7, "Metal", "Black", "laptop", null);
    }
}
