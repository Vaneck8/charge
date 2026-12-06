package com.charge.backend.controller;

import com.charge.backend.dto.TeamDtos.TeamRequest;
import com.charge.backend.dto.TeamDtos.TeamResponse;
import com.charge.backend.security.CurrentUser;
import com.charge.backend.service.TeamService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/teams")
@RequiredArgsConstructor
@PreAuthorize("hasRole('COACH')")
public class TeamController {

    private final TeamService teamService;

    @GetMapping
    public List<TeamResponse> list() {
        return teamService.list(CurrentUser.id());
    }

    @PostMapping
    public ResponseEntity<TeamResponse> create(@Valid @RequestBody TeamRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(teamService.create(CurrentUser.id(), request));
    }

    @PutMapping("/{teamId}")
    public TeamResponse update(@PathVariable Long teamId, @Valid @RequestBody TeamRequest request) {
        return teamService.update(CurrentUser.id(), teamId, request);
    }

    @DeleteMapping("/{teamId}")
    public ResponseEntity<Void> delete(@PathVariable Long teamId) {
        teamService.delete(CurrentUser.id(), teamId);
        return ResponseEntity.noContent().build();
    }
}
