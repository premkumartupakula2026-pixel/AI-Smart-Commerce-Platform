package com.shopsense.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class AgentDtos {
    private AgentDtos() {}

    public record AgentRequest(UUID conversationId, @NotBlank @Size(max = 2000) String query) {}
    public record ToolExecutionResponse(String toolName, String status, String summary, long durationMs) {}
    public record AgentResponse(UUID conversationId, String answer, List<ProductDtos.ProductResponse> products, List<ToolExecutionResponse> toolExecutions, List<String> suggestedQueries) {}
    public record ConversationResponse(UUID id, String title, boolean active, Instant createdAt, Instant updatedAt) {}
    public record ChatMessageResponse(UUID id, String role, String content, String toolSummary, String productRefs, Instant createdAt) {}
    public record ConversationDetailResponse(ConversationResponse conversation, List<ChatMessageResponse> messages) {}
}
