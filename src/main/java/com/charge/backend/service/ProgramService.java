package com.charge.backend.service;

import com.charge.backend.domain.BlockMethod;
import com.charge.backend.domain.Exercise;
import com.charge.backend.domain.ExercisePhase;
import com.charge.backend.domain.Program;
import com.charge.backend.domain.ProgramBlock;
import com.charge.backend.domain.ProgramExercise;
import com.charge.backend.domain.TrainingSession;
import com.charge.backend.domain.User;
import com.charge.backend.domain.WarmupExercise;
import com.charge.backend.dto.ProgramDtos.*;
import com.charge.backend.exception.ForbiddenOperationException;
import com.charge.backend.exception.ResourceNotFoundException;
import com.charge.backend.repository.ExerciseRepository;
import com.charge.backend.repository.ProgramRepository;
import com.charge.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ProgramService {

    /** Index de bloc réservé à l'échauffement. Les ateliers commencent à 1. */
    private static final int WARMUP_BLOCK_INDEX = 0;

    private final ProgramRepository programRepository;
    private final ExerciseRepository exerciseRepository;
    private final UserRepository userRepository;
    private final PlayerService playerService;
    private final TrainingSessionService trainingSessionService;

    @Transactional
    public ProgramResponse create(Long coachId, CreateProgramRequest request) {
        User coach = userRepository.findById(coachId)
                .orElseThrow(() -> new ResourceNotFoundException("Préparateur introuvable : " + coachId));

        Program program = Program.builder()
                .name(request.name())
                .description(request.description())
                .warmupDurationMinutes(request.warmupDurationMinutes())
                .coach(coach)
                .build();

        program.setWarmupExercises(buildWarmup(program, request.warmupExercises()));
        program.setBlocks(buildBlocks(program, request.blocks()));

        programRepository.save(program);
        return toResponse(program);
    }

    /** Le préparateur modifie un programme existant (nom, description, échauffement, ateliers/exercices). */
    @Transactional
    public ProgramResponse update(Long coachId, Long programId, CreateProgramRequest request) {
        Program program = getOwnedProgram(coachId, programId);

        program.setName(request.name());
        program.setDescription(request.description());
        program.setWarmupDurationMinutes(request.warmupDurationMinutes());

        // orphanRemoval = true : on vide la collection existante plutôt que de la remplacer,
        // sinon Hibernate lève "A collection with cascade=all-delete-orphan was no longer referenced".
        program.getWarmupExercises().clear();
        program.getWarmupExercises().addAll(buildWarmup(program, request.warmupExercises()));

        program.getBlocks().clear();
        program.getBlocks().addAll(buildBlocks(program, request.blocks()));

        programRepository.save(program);
        return toResponse(program);
    }

    public List<ProgramResponse> list(Long coachId) {
        return programRepository.findByCoachIdOrderByCreatedAtDesc(coachId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public void delete(Long coachId, Long programId) {
        programRepository.delete(getOwnedProgram(coachId, programId));
    }

    /** Assigne l'échauffement puis tous les ateliers du programme à chaque joueur listé. */
    @Transactional
    public AssignProgramResponse assign(Long coachId, Long programId, AssignProgramRequest request) {
        Program program = getOwnedProgram(coachId, programId);
        User coach = program.getCoach();
        int totalExercises = assignToPlayers(coach, coachId, program, request.playerIds());
        return new AssignProgramResponse(request.playerIds().size(), totalExercises);
    }

    /**
     * Renvoie le programme à tous les joueurs qui l'ont déjà reçu.
     * Pratique quand le préparateur corrige un programme et veut pousser la mise à jour sans réassigner un par un.
     */
    @Transactional
    public AssignProgramResponse resend(Long coachId, Long programId) {
        Program program = getOwnedProgram(coachId, programId);
        User coach = program.getCoach();
        List<Long> playerIds = exerciseRepository.findDistinctPlayerIdsBySourceProgramId(programId);
        if (playerIds.isEmpty()) {
            throw new IllegalArgumentException("Ce programme n'a encore été assigné à aucun joueur.");
        }
        int totalExercises = assignToPlayers(coach, coachId, program, playerIds);
        return new AssignProgramResponse(playerIds.size(), totalExercises);
    }

    // ------------------------------------------------------------------ Construction

    private List<WarmupExercise> buildWarmup(Program program, List<WarmupExerciseRequest> requests) {
        List<WarmupExercise> result = new ArrayList<>();
        if (requests == null) {
            return result;
        }
        int order = 0;
        for (WarmupExerciseRequest req : requests) {
            result.add(WarmupExercise.builder()
                    .program(program)
                    .title(req.title())
                    .sets(req.sets())
                    .reps(req.reps())
                    .videoUrl(req.videoUrl())
                    .consigne(req.consigne())
                    .orderIndex(order++)
                    .build());
        }
        return result;
    }

    private List<ProgramBlock> buildBlocks(Program program, List<ProgramBlockRequest> requests) {
        List<ProgramBlock> blocks = new ArrayList<>();
        int blockOrder = 0;
        for (ProgramBlockRequest blockReq : requests) {
            ProgramBlock block = ProgramBlock.builder()
                    .program(program)
                    .blockMethod(blockReq.blockMethod())
                    .label(blockReq.label())
                    .recoveryTimeSeconds(blockReq.recoveryTimeSeconds())
                    .orderIndex(blockOrder++)
                    .build();

            List<ProgramExercise> exercises = new ArrayList<>();
            int exOrder = 0;
            for (ProgramExerciseRequest exReq : blockReq.exercises()) {
                exercises.add(ProgramExercise.builder()
                        .block(block)
                        .title(exReq.title())
                        .referenceExerciseName(blank(exReq.referenceExerciseName()))
                        .sets(exReq.sets())
                        .reps(exReq.reps())
                        .tempo(exReq.tempo())
                        .regime(exReq.regime())
                        .isoHoldSeconds(exReq.isoHoldSeconds())
                        .repsPerCluster(exReq.repsPerCluster())
                        .intraRestSeconds(exReq.intraRestSeconds())
                        .loadKg(exReq.loadKg())
                        .videoUrl(exReq.videoUrl())
                        .consigne(exReq.consigne())
                        .recoveryTimeSeconds(exReq.recoveryTimeSeconds())
                        .percentRm(exReq.percentRm())
                        .orderIndex(exOrder++)
                        .build());
            }
            block.setExercises(exercises);
            blocks.add(block);
        }
        return blocks;
    }

    // ------------------------------------------------------------------ Assignation

    /**
     * Recopie le programme en exercices assignés à chaque joueur.
     *
     * ATTENTION : tout champ ajouté à Exercise doit être recopié ici. Le builder Lombok
     * n'échoue pas sur un champ oublié — le joueur recevrait une séance amputée en silence.
     */
    private int assignToPlayers(User coach, Long coachId, Program program, List<Long> playerIds) {
        int warmupCount = program.getWarmupExercises().size();
        int mainCount = program.getBlocks().stream().mapToInt(b -> b.getExercises().size()).sum();
        int totalExercises = warmupCount + mainCount;

        for (Long playerId : playerIds) {
            User player = playerService.getPlayerOwnedByCoach(coachId, playerId);
            TrainingSession session = trainingSessionService.resolveOpenSession(playerId, LocalDate.now());

            // 1) Échauffement — blockIndex 0, phase ECHAUFFEMENT.
            int warmupOrder = 0;
            for (WarmupExercise wu : sortedByOrder(program.getWarmupExercises())) {
                Exercise exercise = Exercise.builder()
                        .title(wu.getTitle())
                        .sets(wu.getSets())
                        .reps(wu.getReps())
                        .videoUrl(wu.getVideoUrl())
                        .consigne(wu.getConsigne())
                        .phase(ExercisePhase.ECHAUFFEMENT)
                        .warmupDurationMinutes(program.getWarmupDurationMinutes())
                        .blockMethod(BlockMethod.SIMPLE)
                        .blockIndex(WARMUP_BLOCK_INDEX)
                        .orderIndex(warmupOrder++)
                        .player(player)
                        .assignedBy(coach)
                        .sourceProgramId(program.getId())
                        .sessionId(session.getId())
                        .sessionNumber(session.getSessionNumber())
                        .build();
                exerciseRepository.save(exercise);
            }

            // 2) Corps de séance — les ateliers commencent à 1.
            int blockIndex = 1;
            for (ProgramBlock block : program.getBlocks()) {
                BlockMethod method = block.resolvedMethod();
                for (ProgramExercise pe : block.getExercises()) {
                    Exercise exercise = Exercise.builder()
                            .title(pe.getTitle())
                            .referenceExerciseName(pe.getReferenceExerciseName())
                            .sets(pe.getSets())
                            .reps(pe.getReps())
                            .tempo(pe.getTempo())
                            .regime(pe.getRegime())
                            .isoHoldSeconds(pe.getIsoHoldSeconds())
                            .repsPerCluster(pe.getRepsPerCluster())
                            .intraRestSeconds(pe.getIntraRestSeconds())
                            .loadKg(pe.getLoadKg())
                            .videoUrl(pe.getVideoUrl())
                            .consigne(pe.getConsigne())
                            .recoveryTimeSeconds(pe.getRecoveryTimeSeconds())
                            .percentRm(pe.getPercentRm())
                            .phase(ExercisePhase.PRINCIPAL)
                            .blockMethod(method)
                            .blockIndex(blockIndex)
                            .blockRecoveryTimeSeconds(block.getRecoveryTimeSeconds())
                            .orderIndex(pe.getOrderIndex())
                            .player(player)
                            .assignedBy(coach)
                            .sourceProgramId(program.getId())
                            .sessionId(session.getId())
                            .sessionNumber(session.getSessionNumber())
                            .build();
                    exerciseRepository.save(exercise);
                }
                blockIndex++;
            }
        }
        return totalExercises;
    }

    // ------------------------------------------------------------------ Utilitaires

    private static List<WarmupExercise> sortedByOrder(List<WarmupExercise> list) {
        return list.stream()
                .sorted(java.util.Comparator.comparing(
                        WarmupExercise::getOrderIndex,
                        java.util.Comparator.nullsLast(java.util.Comparator.naturalOrder())))
                .toList();
    }

    /** Normalise une chaîne vide en null — un referenceExerciseName vide ne doit jamais être stocké. */
    private static String blank(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    private Program getOwnedProgram(Long coachId, Long programId) {
        Program program = programRepository.findById(programId)
                .orElseThrow(() -> new ResourceNotFoundException("Programme introuvable : " + programId));
        if (!program.getCoach().getId().equals(coachId)) {
            throw new ForbiddenOperationException("Ce programme ne vous appartient pas.");
        }
        return program;
    }

    private ProgramResponse toResponse(Program program) {
        List<WarmupExerciseResponse> warmup = sortedByOrder(program.getWarmupExercises()).stream()
                .map(w -> new WarmupExerciseResponse(
                        w.getId(), w.getTitle(), w.getSets(), w.getReps(),
                        w.getVideoUrl(), w.getConsigne(), w.getOrderIndex()))
                .toList();

        List<ProgramBlockResponse> blocks = program.getBlocks().stream()
                .map(b -> new ProgramBlockResponse(
                        b.getId(),
                        b.resolvedMethod(),
                        b.getLabel(),
                        b.getRecoveryTimeSeconds(),
                        b.getOrderIndex(),
                        b.getExercises().stream()
                                .map(e -> new ProgramExerciseResponse(
                                        e.getId(), e.getTitle(), e.getReferenceExerciseName(),
                                        e.getSets(), e.getReps(), e.getTempo(),
                                        e.getRegime(), e.getIsoHoldSeconds(),
                                        e.getRepsPerCluster(), e.getIntraRestSeconds(),
                                        e.getLoadKg(), e.getVideoUrl(), e.getConsigne(),
                                        e.getRecoveryTimeSeconds(), e.getPercentRm(), e.getOrderIndex()))
                                .toList()
                ))
                .toList();

        return new ProgramResponse(
                program.getId(), program.getName(), program.getDescription(),
                program.getWarmupDurationMinutes(), warmup, blocks);
    }
}
