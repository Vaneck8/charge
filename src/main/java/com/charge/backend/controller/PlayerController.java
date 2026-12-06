package com.charge.backend.controller;

import com.charge.backend.dto.PlayerDtos.CreatePlayerRequest;
import com.charge.backend.dto.PlayerDtos.PlayerResponse;
import com.charge.backend.security.CurrentUser;
import com.charge.backend.dto.TeamDtos.AssignTeamRequest;
import com.charge.backend.service.AvatarService;
import com.charge.backend.service.PlayerService;
import org.springframework.http.MediaType;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/players")
@RequiredArgsConstructor
@PreAuthorize("hasRole('COACH')")
public class PlayerController {

    private final PlayerService playerService;
    private final AvatarService avatarService;

    @PostMapping
    public ResponseEntity<PlayerResponse> createPlayer(@Valid @RequestBody CreatePlayerRequest request) {
        PlayerResponse response = playerService.createPlayer(CurrentUser.id(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /** Liste l'effectif ; avec ?teamId=… on ne garde que les joueurs de cette équipe. */
    @GetMapping
    public List<PlayerResponse> listPlayers(@RequestParam(required = false) Long teamId) {
        return playerService.listPlayers(CurrentUser.id(), teamId);
    }

    /** Change l'équipe d'un joueur (teamId null = sans équipe). */
    @PutMapping("/{playerId}/team")
    public PlayerResponse assignTeam(@PathVariable Long playerId, @RequestBody AssignTeamRequest request) {
        return playerService.assignTeam(CurrentUser.id(), playerId, request.teamId());
    }

    /** Le préparateur définit la photo d'un de ses joueurs (corps = image brute). */
    @PutMapping(value = "/{playerId}/avatar", consumes = MediaType.ALL_VALUE)
    public PlayerResponse uploadPlayerAvatar(@PathVariable Long playerId, @RequestBody byte[] data) {
        playerService.getPlayerOwnedByCoach(CurrentUser.id(), playerId);
        avatarService.save(playerId, data);
        return playerService.getPlayer(CurrentUser.id(), playerId);
    }

    @DeleteMapping("/{playerId}/avatar")
    public PlayerResponse deletePlayerAvatar(@PathVariable Long playerId) {
        playerService.getPlayerOwnedByCoach(CurrentUser.id(), playerId);
        avatarService.delete(playerId);
        return playerService.getPlayer(CurrentUser.id(), playerId);
    }

    @GetMapping("/{playerId}")
    public PlayerResponse getPlayer(@PathVariable Long playerId) {
        return playerService.getPlayer(CurrentUser.id(), playerId);
    }

    /** Supprime un joueur et toutes ses données associées. Action irréversible. */
    @DeleteMapping("/{playerId}")
    public ResponseEntity<Void> deletePlayer(@PathVariable Long playerId) {
        playerService.deletePlayer(CurrentUser.id(), playerId);
        return ResponseEntity.noContent().build();
    }
}
