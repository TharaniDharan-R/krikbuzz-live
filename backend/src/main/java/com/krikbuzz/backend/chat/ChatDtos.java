package com.krikbuzz.backend.chat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class ChatDtos {

    private ChatDtos() {
    }

    public record PostChatRequest(
            @NotBlank(message = "Message text cannot be empty")
            @Size(max = 300, message = "Message must be 300 characters or fewer")
            String text
    ) {
    }

    public record ChatMessageResponse(
            String id,
            String matchId,
            String userId,
            String userName,
            String userRole,
            String text,
            Instant createdAt
    ) {
        public static ChatMessageResponse from(ChatMessageDocument doc) {
            return new ChatMessageResponse(
                    doc.getId(),
                    doc.getMatchId(),
                    doc.getUserId(),
                    doc.getUserName(),
                    doc.getUserRole(),
                    doc.getText(),
                    doc.getCreatedAt()
            );
        }
    }

    public record ChatHistoryResponse(
            String matchId,
            List<ChatMessageResponse> messages
    ) {
    }
}
