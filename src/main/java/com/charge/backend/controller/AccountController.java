package com.charge.backend.controller;

import com.charge.backend.dto.AccountDtos.ChangePasswordRequest;
import com.charge.backend.dto.AccountDtos.ProfileResponse;
import com.charge.backend.security.CurrentUser;
import com.charge.backend.service.AccountService;
import com.charge.backend.service.AvatarService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/account")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;
    private final AvatarService avatarService;

    /** Profil de l'utilisateur connecté (nom, rôle, équipe, version de la photo). */
    @GetMapping("/me")
    public ProfileResponse me() {
        return accountService.profile(CurrentUser.id());
    }

    /** Envoie ma photo de profil : le corps de la requête est l'image brute (JPEG, PNG ou WebP). */
    @PutMapping(value = "/avatar", consumes = MediaType.ALL_VALUE)
    public ProfileResponse uploadAvatar(@RequestBody byte[] data) {
        avatarService.save(CurrentUser.id(), data);
        return accountService.profile(CurrentUser.id());
    }

    @DeleteMapping("/avatar")
    public ResponseEntity<Void> deleteAvatar() {
        avatarService.delete(CurrentUser.id());
        return ResponseEntity.noContent().build();
    }

    /** Accessible au préparateur comme au joueur : chacun change son propre mot de passe. */
    @PatchMapping("/password")
    public ResponseEntity<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        accountService.changePassword(CurrentUser.id(), request);
        return ResponseEntity.noContent().build();
    }
}
