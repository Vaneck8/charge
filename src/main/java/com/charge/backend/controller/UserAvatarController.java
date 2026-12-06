package com.charge.backend.controller;

import com.charge.backend.security.CurrentUser;
import com.charge.backend.service.AvatarService;
import com.charge.backend.service.AvatarService.AvatarData;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserAvatarController {

    private final AvatarService avatarService;

    /** Photo de profil d'un utilisateur visible par l'appelant (404 s'il n'en a pas). */
    @GetMapping("/{userId}/avatar")
    public ResponseEntity<byte[]> avatar(@PathVariable Long userId) {
        AvatarData a = avatarService.read(CurrentUser.id(), userId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(a.contentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(7)).cachePrivate())
                .eTag("\"" + a.version() + "\"")
                .body(a.data());
    }
}
