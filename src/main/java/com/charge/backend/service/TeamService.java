package com.charge.backend.service;

import com.charge.backend.domain.Role;
import com.charge.backend.domain.Team;
import com.charge.backend.domain.User;
import com.charge.backend.dto.TeamDtos.TeamRequest;
import com.charge.backend.dto.TeamDtos.TeamResponse;
import com.charge.backend.exception.ForbiddenOperationException;
import com.charge.backend.exception.ResourceNotFoundException;
import com.charge.backend.repository.TeamRepository;
import com.charge.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TeamService {

    private final TeamRepository teamRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<TeamResponse> list(Long coachId) {
        return teamRepository.findByCoachIdOrderByNameAsc(coachId).stream().map(this::toResponse).toList();
    }

    @Transactional
    public TeamResponse create(Long coachId, TeamRequest request) {
        User coach = userRepository.findById(coachId)
                .orElseThrow(() -> new ResourceNotFoundException("Préparateur introuvable : " + coachId));
        if (coach.getRole() != Role.COACH) {
            throw new ForbiddenOperationException("Seul un préparateur physique peut créer une équipe.");
        }
        String name = request.name().trim();
        if (teamRepository.existsByCoachIdAndNameIgnoreCase(coachId, name)) {
            throw new IllegalArgumentException("Tu as déjà une équipe nommée « " + name + " ».");
        }
        Team team = Team.builder().name(name).color(normalizeColor(request.color())).coach(coach).build();
        return toResponse(teamRepository.save(team));
    }

    @Transactional
    public TeamResponse update(Long coachId, Long teamId, TeamRequest request) {
        Team team = getOwned(coachId, teamId);
        String name = request.name().trim();
        if (teamRepository.existsByCoachIdAndNameIgnoreCaseAndIdNot(coachId, name, teamId)) {
            throw new IllegalArgumentException("Tu as déjà une équipe nommée « " + name + " ».");
        }
        team.setName(name);
        team.setColor(normalizeColor(request.color()));
        return toResponse(teamRepository.save(team));
    }

    /** Supprime l'équipe ; ses joueurs restent dans l'effectif, simplement sans équipe. */
    @Transactional
    public void delete(Long coachId, Long teamId) {
        Team team = getOwned(coachId, teamId);
        userRepository.clearTeam(team.getId());
        teamRepository.delete(team);
    }

    public Team getOwned(Long coachId, Long teamId) {
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Équipe introuvable : " + teamId));
        if (!team.getCoach().getId().equals(coachId)) {
            throw new ForbiddenOperationException("Cette équipe ne t'appartient pas.");
        }
        return team;
    }

    private TeamResponse toResponse(Team t) {
        return new TeamResponse(t.getId(), t.getName(), t.getColor(), userRepository.countByTeamId(t.getId()));
    }

    private static String normalizeColor(String color) {
        return color == null || color.isBlank() ? null : color.toUpperCase();
    }
}
