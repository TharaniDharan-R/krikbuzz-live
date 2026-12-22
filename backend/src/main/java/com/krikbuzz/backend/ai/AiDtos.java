package com.krikbuzz.backend.ai;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AiDtos {

    private AiDtos() {
    }

    public record AskRequest(
            @NotBlank(message = "Question cannot be empty")
            @Size(max = 300, message = "Question must be 300 characters or fewer")
            String question
    ) {
    }

    public record AskResponse(String answer) {
    }
}
