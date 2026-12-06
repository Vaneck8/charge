package com.charge.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class TeamDtos {

    public record TeamRequest(
            @NotBlank(message = "Le nom de l'équipe est obligatoire")
            @Size(max = 80, message = "80 caractères maximum")
            String name,
            @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "Couleur invalide (format #RRGGBB)")
            String color
    ) {}

    public record TeamResponse(Long id, String name, String color, long playerCount) {}

    /** teamId null = retirer le joueur de son équipe. */
    public record AssignTeamRequest(Long teamId) {}
}
