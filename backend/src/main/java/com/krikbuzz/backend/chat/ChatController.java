package com.krikbuzz.backend.chat;

import com.krikbuzz.backend.auth.AuthDtos;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/matches/{id}/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping
    public ChatDtos.ChatHistoryResponse getChatHistory(@PathVariable("id") String matchId) {
        return chatService.getHistory(matchId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ChatDtos.ChatMessageResponse postChat(
            @PathVariable("id") String matchId,
            @AuthenticationPrincipal AuthDtos.AuthUserPrincipal user,
            @Valid @RequestBody ChatDtos.PostChatRequest request
    ) {
        return chatService.postMessage(matchId, user, request);
    }
}
