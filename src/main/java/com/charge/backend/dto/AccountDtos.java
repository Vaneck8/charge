package com.charge.backend.dto;

import com.charge.backend.domain.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AccountDtos {

    public record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank @Size(min = 8, message = "Le nouveau mot de passe doit contenir au moins 8 caractères") String newPassword
    ) {}

    public record ProfileResponse(
            Long id,
            String fullName,
            String email,
            Role role,
            String poste,
            String initials,
            Long teamId,
            String teamName,
            Long avatarVersion
    ) {}
}
