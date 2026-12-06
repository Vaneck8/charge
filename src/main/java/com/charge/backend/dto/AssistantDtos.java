package com.charge.backend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public class AssistantDtos {

    /** role : "user" (le préparateur) ou "model" (l'assistant). */
    public record ChatMessage(
            @Pattern(regexp = "user|model", message = "role invalide") String role,
            @NotBlank @Size(max = 4000, message = "Message trop long (4000 caractères maximum)") String text
    ) {}

    public record ChatRequest(@NotEmpty @Size(max = 40) List<@Valid ChatMessage> messages) {}

    /** Une action réellement exécutée par l'assistant (affichée comme une pastille dans le chat). */
    public record ActionLog(String summary, boolean ok) {}

    public record ChatResponse(String reply, List<ActionLog> actions) {}

    public record StatusResponse(boolean available, String model) {}
}
