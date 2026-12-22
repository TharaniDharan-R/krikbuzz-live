package com.krikbuzz.backend.chat;

import com.krikbuzz.backend.ai.AiProvider;
import com.krikbuzz.backend.auth.AuthDtos;
import com.krikbuzz.backend.exception.ApiException;
import com.krikbuzz.backend.match.MatchService;
import com.krikbuzz.backend.realtime.MatchBroadcaster;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
public class ChatService {

    private final ChatMessageRepository chatRepository;
    private final MatchService matchService;
    private final ChatRateLimiter rateLimiter;
    private final LocalModerationFilter localModerationFilter;
    private final AiProvider aiProvider;
    private final MatchBroadcaster broadcaster;

    public ChatService(
            ChatMessageRepository chatRepository,
            MatchService matchService,
            ChatRateLimiter rateLimiter,
            LocalModerationFilter localModerationFilter,
            AiProvider aiProvider,
            MatchBroadcaster broadcaster
    ) {
        this.chatRepository = chatRepository;
        this.matchService = matchService;
        this.rateLimiter = rateLimiter;
        this.localModerationFilter = localModerationFilter;
        this.aiProvider = aiProvider;
        this.broadcaster = broadcaster;
    }

    public ChatDtos.ChatHistoryResponse getHistory(String matchId) {
        matchService.requireMatch(matchId);
        List<ChatMessageDocument> docs = new ArrayList<>(chatRepository.findTop50ByMatchIdOrderByCreatedAtDesc(matchId));
        Collections.reverse(docs);
        List<ChatDtos.ChatMessageResponse> messages = docs.stream()
                .map(ChatDtos.ChatMessageResponse::from)
                .toList();
        return new ChatDtos.ChatHistoryResponse(matchId, messages);
    }

    public ChatDtos.ChatMessageResponse postMessage(
            String matchId,
            AuthDtos.AuthUserPrincipal user,
            ChatDtos.PostChatRequest request
    ) {
        matchService.requireMatch(matchId);

        if (!rateLimiter.allow(user.id())) {
            throw new ApiException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "RATE_LIMITED",
                    "Rate limit exceeded: maximum 5 messages per 10 seconds"
            );
        }

        String text = request.text().trim();
        boolean abusive = localModerationFilter.isAbusive(text)
                || aiProvider.moderateChatMessage(text).orElse(false);
        if (abusive) {
            throw new ApiException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "MESSAGE_BLOCKED",
                    "Message blocked by moderation policy. Please keep fan chat respectful."
            );
        }

        ChatMessageDocument saved = chatRepository.save(new ChatMessageDocument(
                matchId,
                user.id(),
                user.name(),
                user.role().name(),
                text,
                Instant.now()
        ));

        ChatDtos.ChatMessageResponse response = ChatDtos.ChatMessageResponse.from(saved);
        broadcaster.broadcastChat(matchId, response);
        return response;
    }
}
