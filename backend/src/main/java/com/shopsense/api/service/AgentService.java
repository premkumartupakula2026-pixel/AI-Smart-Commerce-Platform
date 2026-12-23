package com.shopsense.api.service;

import com.shopsense.api.dto.AgentDtos.*;
import com.shopsense.api.dto.CartDtos.AddItemRequest;
import com.shopsense.api.dto.CartDtos.CartResponse;
import com.shopsense.api.dto.WishlistDtos.AddWishlistItemRequest;
import com.shopsense.api.dto.OrderDtos.OrderResponse;
import com.shopsense.api.dto.ProductDtos.ProductResponse;
import com.shopsense.api.entity.*;
import com.shopsense.api.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@Transactional
public class AgentService {
    private final ConversationRepository conversations;
    private final ChatMessageRepository messages;
    private final AgentExecutionRepository executions;
    private final UserRepository users;
    private final AIProductSearchService ai;
    private final ProductService products;
    private final CartService cart;
    private final WishlistService wishlist;
    private final OrderService orders;
    private final GeminiService gemini;

    public AgentService(ConversationRepository conversations, ChatMessageRepository messages, AgentExecutionRepository executions,
                        UserRepository users, AIProductSearchService ai, ProductService products, CartService cart,
                        WishlistService wishlist, OrderService orders, GeminiService gemini) {
        this.conversations = conversations;
        this.messages = messages;
        this.executions = executions;
        this.users = users;
        this.ai = ai;
        this.products = products;
        this.cart = cart;
        this.wishlist = wishlist;
        this.orders = orders;
        this.gemini = gemini;
    }

    // Tool services own their transactions. A failed tool must not roll back the
    // conversation and its error audit, or leave the outer transaction rollback-only.
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public AgentResponse run(UUID conversationId, String query, String email) {
        Conversation conversation = getOrCreateConversation(conversationId, email);
        saveMessage(conversation, "user", query, null, null);

        String normalized = query == null ? "" : query.strip().toLowerCase(Locale.ROOT);
        String plannedTool = gemini.planAgentAction(query).map(GeminiService.AgentPlan::toolName).orElse(null);
        List<ProductResponse> referenced = getReferencedProducts(conversation, normalized);
        List<ToolExecutionResponse> tools = new ArrayList<>();
        List<ProductResponse> resultProducts = List.of();
        String answer;

        if ("compareProducts".equals(plannedTool) || normalized.contains("compare")) {
            resultProducts = comparisonSelection(normalized, referenced);
            if (resultProducts.size() < 2) {
                answer = "Search for products first, then tell me which results to compare.";
            } else {
                var selected = resultProducts.stream().map(ProductResponse::id).toList();
                var response = executeTool(conversation, tools, "compareProducts", () -> ai.compare(selected));
                answer = response == null ? "I could not compare those products." : ((com.shopsense.api.dto.AiDtos.CompareResponse) response).summary();
            }
        } else if (normalized.matches("^(?:please\\s+)?(?:add|put|save)\\s+(?:the\\s+)?(?:first|1st|second|2nd|third|3rd)(?:\\s+(?:one|result|product|item))?\\s+(?:to|in|into)\\s+(?:(?:my|the)\\s+)?(?:wishlist|favourites|favorites)\\s*[.!]?$")) {
            UUID productId = resolveProductId(normalized, referenced);
            if (email == null || productId == null) {
                answer = email == null ? "Please log in before changing your wishlist." : "Search for products first, then say Add the first one to my wishlist.";
            } else {
                Object response = executeTool(conversation, tools, "addToWishlist", () -> wishlist.add(email, new AddWishlistItemRequest(productId)));
                answer = response == null ? "I could not save that product to your wishlist. Please try again." : "The selected product was saved to your wishlist.";
            }
        } else if (normalized.matches("^(?:please\\s+)?(?:add|put)\\s+(?:the\\s+)?(?:first|1st|second|2nd|third|3rd)(?:\\s+(?:one|result|product|item))?\\s+(?:to|in|into)\\s+(?:(?:my|the)\\s+)?(?:cart|bag)\\s*[.!]?$")) {
            UUID productId = resolveProductId(normalized, referenced);
            if (email == null || productId == null) {
                answer = email == null ? "Please log in before adding a product to your cart." : "Search for products first, then say Add the first one to my cart.";
            } else {
                Object response = executeTool(conversation, tools, "addToCart", () -> cart.add(email, new AddItemRequest(productId, 1)));
                answer = response == null ? "I could not add that product to your cart. Check availability or try again." : "The selected product was added to your cart. It is ready for your review; no purchase was made.";
            }
        } else if (normalized.contains("check stock") || (!referenced.isEmpty() && ("checkStock".equals(plannedTool) || normalized.contains("stock") || normalized.contains("available")))) {
            UUID productId = resolveProductId(normalized, referenced);
            if (productId == null) {
                answer = "Search for a product first, then ask me to check the stock of a specific result.";
            } else {
                Object response = executeTool(conversation, tools, "checkStock", () -> products.findById(productId));
                if (response instanceof ProductResponse product) {
                    resultProducts = List.of(product);
                    answer = product.stock() > 0 ? product.name() + " has " + product.stock() + " units in stock." : product.name() + " is currently out of stock.";
                } else {
                    answer = "I could not check stock for that product. Please try again.";
                }
            }
        } else if ("addToCart".equals(plannedTool) || "addToWishlist".equals(plannedTool)) {
            answer = "I have not changed your cart or wishlist. To add a specific result, say Add the first one to my cart or Add the first one to my wishlist.";
        } else if ("getCartSummary".equals(plannedTool) || normalized.contains("cart") || normalized.contains("bag")) {
            if (email == null) {
                answer = "Please log in to view your cart summary.";
            } else {
                Object response = executeTool(conversation, tools, "getCartSummary", () -> cart.get(email));
                CartResponse summary = (CartResponse) response;
                answer = summary == null ? "I could not load your cart right now. Please try again." : "Your cart has " + summary.itemCount() + " items. The total is ₹" + summary.total().toPlainString() + ".";
            }
        } else if (normalized.contains("order status") || normalized.contains("track order")) {
            if (email == null) {
                answer = "Please log in to view order status.";
            } else {
                Object response = executeTool(conversation, tools, "getOrderStatus", () -> orders.getOrders(email));
                @SuppressWarnings("unchecked")
                List<OrderResponse> orderList = (List<OrderResponse>) response;
                answer = orderList == null ? "I could not load your order status. Please try again." : orderList.isEmpty() ? "You do not have any orders yet." : "Your latest order status is " + orderList.getFirst().status() + ".";
            }
        } else {
            Object response = executeTool(conversation, tools, "searchProducts", () -> ai.search(query));
            var search = (com.shopsense.api.dto.AiDtos.SearchResponse) response;
            resultProducts = search == null ? List.of() : search.products().stream().limit(5).toList();
            answer = search == null ? "Product search is unavailable right now. Please try again." : search.products().isEmpty()
                ? "I could not find an exact catalog match. Try specifying a category, brand, or budget."
                : "I found " + search.products().size() + " verified catalog options. " + aiAssistantExplanation(search.products());
        }

        if (!resultProducts.isEmpty()) conversation.setContextJson(buildContext(resultProducts));
        conversations.save(conversation);
        saveMessage(conversation, "assistant", answer, tools.isEmpty() ? null : tools.stream().map(ToolExecutionResponse::toolName).toList().toString(),
            resultProducts.isEmpty() ? null : resultProducts.stream().map(product -> product.id().toString()).toList().toString());

        return new AgentResponse(conversation.getId(), answer, resultProducts, tools,
            List.of("Only show HP laptops", "Compare the first two", "Add the second one to my wishlist"));
    }

    public List<ConversationResponse> listConversations(String email) {
        return conversations.findByUserEmailIgnoreCaseAndActiveTrueOrderByUpdatedAtDesc(email).stream().map(this::conversationResponse).toList();
    }

    public ConversationDetailResponse getConversation(UUID id, String email) {
        Conversation conversation = ownedConversation(id, email);
        List<ChatMessage> history = new ArrayList<>(messages.findTop20ByConversationOrderByCreatedAtDesc(conversation));
        Collections.reverse(history);
        List<ChatMessageResponse> chat = history.stream().map(message -> new ChatMessageResponse(message.getId(), message.getRole(), message.getContent(), message.getToolSummary(), message.getProductRefs(), message.getCreatedAt())).toList();
        return new ConversationDetailResponse(conversationResponse(conversation), chat);
    }

    public void deleteConversation(UUID id, String email) {
        Conversation conversation = ownedConversation(id, email);
        conversation.setActive(false);
        conversations.save(conversation);
    }

    private Conversation getOrCreateConversation(UUID id, String email) {
        if (email == null) {
            if (id != null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Conversation access requires login");
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please log in to use conversation memory");
        }
        if (id != null) return ownedConversation(id, email);
        User user = users.findByEmailIgnoreCase(email).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
        Conversation conversation = new Conversation();
        conversation.setUser(user);
        return conversations.save(conversation);
    }

    private Conversation ownedConversation(UUID id, String email) {
        return conversations.findByIdAndUserEmailIgnoreCase(id, email).filter(Conversation::isActive).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation not found"));
    }

    private void saveMessage(Conversation conversation, String role, String content, String toolSummary, String productRefs) {
        ChatMessage message = new ChatMessage();
        message.setConversation(conversation);
        message.setRole(role);
        message.setContent(content);
        message.setToolSummary(toolSummary);
        message.setProductRefs(productRefs);
        messages.save(message);
    }

    private Object executeTool(Conversation conversation, List<ToolExecutionResponse> tools, String name, java.util.concurrent.Callable<Object> action) {
        long started = System.nanoTime();
        try {
            Object result = action.call();
            if (result == null) throw new IllegalStateException("Tool returned no result");
            long duration = (System.nanoTime() - started) / 1_000_000;
            AgentExecution execution = new AgentExecution();
            execution.setConversation(conversation);
            execution.setToolName(name);
            execution.setStatus("success");
            execution.setInputSummary("Structured backend tool request");
            execution.setOutputSummary("Tool completed");
            execution.setDurationMs(duration);
            executions.save(execution);
            tools.add(new ToolExecutionResponse(name, "success", "Completed against live backend services", duration));
            return result;
        } catch (Exception exception) {
            long duration = (System.nanoTime() - started) / 1_000_000;
            AgentExecution execution = new AgentExecution();
            execution.setConversation(conversation);
            execution.setToolName(name);
            execution.setStatus("error");
            execution.setInputSummary("Structured backend tool request");
            execution.setOutputSummary("Tool failed safely");
            execution.setDurationMs(duration);
            executions.save(execution);
            tools.add(new ToolExecutionResponse(name, "error", "Tool could not complete safely", duration));
            return null;
        }
    }

    private List<ProductResponse> getReferencedProducts(Conversation conversation, String normalized) {
        Matcher ordinal = Pattern.compile("\\b(first|1st|second|2nd|third|3rd)\\b").matcher(normalized);
        if (!ordinal.find()) return List.of();
        try {
            var history = messages.findTop20ByConversationOrderByCreatedAtDesc(conversation);
            for (ChatMessage message : history) {
                if (message.getProductRefs() != null && message.getRole().equals("assistant")) {
                    List<String> ids = Arrays.stream(message.getProductRefs().replace("[", "").replace("]", "").split(","))
                        .map(String::trim).filter(value -> !value.isBlank()).toList();
                    List<ProductResponse> refs = new ArrayList<>();
                    for (String id : ids) {
                        // Preserve ordinal identity: never shift later products into a missing slot.
                        ProductResponse product = products.findById(UUID.fromString(id));
                        if (product == null) return List.of();
                        refs.add(product);
                    }
                    return refs;
                }
            }
        } catch (RuntimeException ignored) { }
        return List.of();
    }

    private List<ProductResponse> comparisonSelection(String normalized, List<ProductResponse> referenced) {
        if (normalized.contains("first two")) return referenced.stream().limit(2).toList();
        if (normalized.contains("first three")) return referenced.stream().limit(3).toList();
        List<ProductResponse> selected = new ArrayList<>();
        Matcher ordinals = Pattern.compile("\\b(first|1st|second|2nd|third|3rd)\\b").matcher(normalized);
        while (ordinals.find()) {
            int index = switch (ordinals.group()) {
                case "second", "2nd" -> 1;
                case "third", "3rd" -> 2;
                default -> 0;
            };
            if (index >= referenced.size()) return List.of();
            ProductResponse product = referenced.get(index);
            if (!selected.contains(product)) selected.add(product);
        }
        return selected;
    }

    private UUID resolveProductId(String normalized, List<ProductResponse> referenced) {
        if (normalized.contains("second") || normalized.contains("2nd")) return referenced.size() > 1 ? referenced.get(1).id() : null;
        if (normalized.contains("third") || normalized.contains("3rd")) return referenced.size() > 2 ? referenced.get(2).id() : null;
        if (normalized.contains("first") || normalized.contains("1st")) return !referenced.isEmpty() ? referenced.get(0).id() : null;
        return !referenced.isEmpty() ? referenced.get(0).id() : null;
    }

    private String buildContext(List<ProductResponse> products) {
        if (products.isEmpty()) return "{}";
        return "{\"referencedProductIds\":" + products.stream().limit(4).map(product -> "\"" + product.id() + "\"").toList() + "}";
    }

    private String aiAssistantExplanation(List<ProductResponse> products) {
        if (products.isEmpty()) return "";
        ProductResponse top = products.getFirst();
        return top.name() + " is the first verified option, priced at ₹" + (top.discountPrice() != null ? top.discountPrice() : top.price()).toPlainString() + ".";
    }

    private ConversationResponse conversationResponse(Conversation conversation) {
        return new ConversationResponse(conversation.getId(), conversation.getTitle(), conversation.isActive(), conversation.getCreatedAt(), conversation.getUpdatedAt());
    }
}
