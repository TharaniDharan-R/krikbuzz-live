package com.krikbuzz.backend.ai;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/matches/{id}")
public class AiController {

    private final AskMatchService askMatchService;

    public AiController(AskMatchService askMatchService) {
        this.askMatchService = askMatchService;
    }

    @PostMapping("/ask")
    public AiDtos.AskResponse ask(
            @PathVariable("id") String matchId,
            @Valid @RequestBody AiDtos.AskRequest request
    ) {
        return new AiDtos.AskResponse(askMatchService.answerQuestion(matchId, request.question().trim()));
    }
}
